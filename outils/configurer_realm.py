"""Idempotently add the web client, including on an already initialized realm.

Only this public client is changed. Users, passwords, roles and other clients are
preserved. This runs on the private Compose network after Keycloak becomes ready.
"""
import json
import os
import sys
import urllib.error
import urllib.parse
import urllib.request

BASE = os.environ.get('KEYCLOAK_INTERNAL_URL', 'http://keycloak:8080')


def request(path, method='GET', data=None, token=None, form=False):
    encoded = None if data is None else (
        urllib.parse.urlencode(data).encode() if form else json.dumps(data).encode())
    headers = {'Content-Type': 'application/x-www-form-urlencoded' if form else 'application/json'}
    if token:
        headers['Authorization'] = 'Bearer ' + token
    req = urllib.request.Request(BASE + path, data=encoded, headers=headers, method=method)
    with urllib.request.urlopen(req, timeout=20) as response:
        body = response.read()
        return json.loads(body) if body else None


def main():
    token = request('/realms/master/protocol/openid-connect/token', 'POST', {
        'grant_type': 'password', 'client_id': 'admin-cli', 'username': 'admin',
        'password': os.environ['KEYCLOAK_ADMIN_PASSWORD'],
    }, form=True)['access_token']
    with open(os.environ.get('REALM_FILE', '/realm/lostloop-realm.json'), encoding='utf-8') as source:
        realm = json.load(source)
    client = next(c for c in realm['clients'] if c['clientId'] == 'lostloop-web')
    existing = request('/admin/realms/lostloop/clients?clientId=lostloop-web', token=token)
    if existing:
        request('/admin/realms/lostloop/clients/' + existing[0]['id'], 'PUT', client, token)
    else:
        request('/admin/realms/lostloop/clients', 'POST', client, token)
    print('Client public LostLoop web configure ; comptes et autres clients conserves.')


if __name__ == '__main__':
    try:
        main()
    except urllib.error.HTTPError as error:
        print('Configuration Keycloak impossible (HTTP ' + str(error.code) + '). Verifier les identifiants prives et les logs Keycloak.', file=sys.stderr)
        sys.exit(1)
