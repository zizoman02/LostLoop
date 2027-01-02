"""Validate real Prometheus metrics, a distributed trace and its correlated logs.

Run after Verifier_LostLoop.ps1 on the complete Compose installation. No tokens or
passwords are written to the report. Missing telemetry is a failure, never a PASS.
"""
import base64
import json
import time
import urllib.error
import urllib.parse
import urllib.request
import uuid
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]


def settings():
    return dict(line.split('=', 1) for line in (ROOT / '.env').read_text().splitlines()
                if line and not line.startswith('#') and '=' in line)


def request(url, *, headers=None, method='GET', body=None, allowed=(200,)):
    req = urllib.request.Request(url, data=body, headers=headers or {}, method=method)
    try:
        response = urllib.request.urlopen(req, timeout=15)
    except urllib.error.HTTPError as error:
        if error.code not in allowed:
            raise RuntimeError('HTTP ' + str(error.code) + ' pendant la verification') from None
        response = error
    with response:
        if response.code not in allowed:
            raise RuntimeError('Statut HTTP inattendu : ' + str(response.code))
        content = response.read()
        return json.loads(content) if content else None


def wait_for(probe, description, timeout=100):
    deadline = time.monotonic() + timeout
    while time.monotonic() < deadline:
        try:
            value = probe()
            if value:
                return value
        except (urllib.error.URLError, RuntimeError, ValueError, KeyError):
            pass
        time.sleep(2)
    raise RuntimeError('Verification non confirmee : ' + description)


def service_names(data):
    result = set()
    def walk(value):
        if isinstance(value, dict):
            if value.get('key') == 'service.name':
                name = value.get('value', {}).get('stringValue')
                if name:
                    result.add(name)
            for child in value.values():
                walk(child)
        elif isinstance(value, list):
            for child in value:
                walk(child)
    walk(data)
    return result


def main():
    config = settings()
    journey = json.loads((ROOT / 'verification.local.json').read_text(encoding='utf-8-sig'))
    if journey.get('result') != 'PASS':
        raise RuntimeError('Executer le parcours REST avant la verification de l’observabilite.')
    grafana_auth = base64.b64encode(('admin:' + config['GRAFANA_ADMIN_PASSWORD']).encode()).decode()
    headers = {'Authorization': 'Basic ' + grafana_auth, 'Accept': 'application/json'}
    grafana = 'http://localhost:3000'
    wait_for(lambda: request(grafana + '/api/health').get('database') == 'ok', 'sante Grafana')
    query = urllib.parse.quote('sum(up{job="lostloop"})', safe='')
    def metrics():
        result = request(grafana + '/api/datasources/proxy/uid/prometheus/api/v1/query?query=' + query, headers=headers)
        values = result['data']['result']
        count = int(float(values[0]['value'][1])) if values else 0
        expected = 8 if 'replicas' in config.get('COMPOSE_PROFILES', '').split(',') else 7
        return count if count >= expected else None
    instances = wait_for(metrics, 'metriques de toutes les instances')

    form = urllib.parse.urlencode({'grant_type': 'client_credentials', 'client_id': 'test-etudiant',
        'client_secret': config['STUDENT_TEST_SECRET']}).encode()
    token = request('http://localhost:8080/realms/lostloop/protocol/openid-connect/token', method='POST',
        body=form, headers={'Content-Type': 'application/x-www-form-urlencoded'})['access_token']
    trace_id = uuid.uuid4().hex
    # This already closed object must produce 409; the request crosses Gateway,
    # Matching and Declaration and therefore proves actual trace propagation.
    request('http://localhost:9000/api/matches?lostId=' + str(journey['lostId']), method='POST',
        headers={'Authorization': 'Bearer ' + token, 'traceparent': '00-' + trace_id + '-' + uuid.uuid4().hex[:16] + '-01'}, allowed=(409,))
    expected = {'ms-gateway', 'ms-matching-service', 'ms-declaration-service'}
    def trace():
        value = request(grafana + '/api/datasources/proxy/uid/tempo/api/traces/' + trace_id, headers=headers)
        names = service_names(value)
        return sorted(names) if expected.issubset(names) else None
    names = wait_for(trace, 'trace distribuee Gateway / Matching / Declaration')
    log_query = urllib.parse.quote('{service_name=~"ms-.*"} | json | traceId="' + trace_id + '"', safe='')
    def logs():
        value = request(grafana + '/api/datasources/proxy/uid/loki/loki/api/v1/query_range?limit=20&query=' + log_query, headers=headers)
        return bool(value['data']['result'])
    wait_for(logs, 'logs Loki correles au traceId')
    dashboard = request(grafana + '/api/dashboards/uid/lostloop-overview', headers=headers)
    if dashboard.get('dashboard', {}).get('uid') != 'lostloop-overview':
        raise RuntimeError('Dashboard LostLoop manquant')
    report = {'result': 'PASS', 'healthyInstancesObserved': instances, 'traceId': trace_id,
        'servicesInTrace': names, 'correlatedLogsObserved': True, 'dashboardProvisioned': True}
    (ROOT / 'observability.local.json').write_text(json.dumps(report, indent=2) + '\n')
    print('Observabilite verifiee : metriques, trace distribuee, logs correles et dashboard.')


if __name__ == '__main__':
    main()
