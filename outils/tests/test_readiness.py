"""Exercise the production PowerShell readiness helper against a local HTTP server."""
import json
import os
from pathlib import Path
import shutil
import subprocess
import tempfile
import threading
import time
import unittest
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer


VERIFIER = Path(__file__).resolve().parents[1] / 'Verifier_LostLoop.ps1'
PWSH = os.environ.get('LOSTLOOP_PWSH') or shutil.which('pwsh') or shutil.which('powershell')
DRIVER = r'''
param([string]$Verifier,[string]$Gateway,[int]$TimeoutSeconds,[int]$StableSeconds,[switch]$ExerciseWrite)
$ErrorActionPreference='Stop'
$BaseUrl=$Gateway
$tokens=$null
$parseErrors=$null
$tree=[System.Management.Automation.Language.Parser]::ParseFile($Verifier,[ref]$tokens,[ref]$parseErrors)
if($parseErrors.Count -ne 0){throw 'Invalid verifier syntax.'}
$wanted=if($ExerciseWrite){'Call'}else{'Wait-LostLoopReady'}
$definition=$tree.Find({param($node)
    $node -is [System.Management.Automation.Language.FunctionDefinitionAst] -and $node.Name -eq $wanted
},$true)
if($null -eq $definition){throw 'Production function not found.'}
. ([scriptblock]::Create($definition.Extent.Text))
if($ExerciseWrite){
    Call 'Post' '/api/declarations' 'readiness-test-token' @{description='fixture'}
}else{
    Wait-LostLoopReady 'readiness-test-token' -TimeoutSeconds $TimeoutSeconds -StableSeconds $StableSeconds -PollMilliseconds 30
}
'''


class ReadinessTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        if not PWSH:
            raise RuntimeError('PowerShell is required; set LOSTLOOP_PWSH to its executable.')

    def exercise(self, policy, *, timeout=2, stable=0, write=False):
        requests = []
        declaration_reads = 0

        class Handler(BaseHTTPRequestHandler):
            def log_message(self, *_):
                pass

            def do_GET(self):
                nonlocal declaration_reads
                requests.append(('GET', self.path))
                if self.path == '/api/declarations':
                    declaration_reads += 1
                    status = policy(declaration_reads)
                else:
                    status = 200
                if status is None:
                    self.close_connection = True
                    return
                body = json.dumps([] if status == 200 else {'status': status}).encode()
                self.send_response(status)
                self.send_header('Content-Type', 'application/json')
                self.send_header('Content-Length', str(len(body)))
                self.end_headers()
                self.wfile.write(body)

            def do_POST(self):
                requests.append(('POST', self.path))
                self.send_response(503)
                self.send_header('Content-Length', '0')
                self.end_headers()

        server = ThreadingHTTPServer(('127.0.0.1', 0), Handler)
        thread = threading.Thread(target=server.serve_forever, daemon=True)
        thread.start()
        try:
            with tempfile.TemporaryDirectory(prefix='lostloop-readiness-') as folder:
                driver = Path(folder) / 'driver.ps1'
                driver.write_text(DRIVER, encoding='utf-8')
                command = [PWSH, '-NoProfile', '-File', str(driver), '-Verifier', str(VERIFIER),
                           '-Gateway', f'http://127.0.0.1:{server.server_port}',
                           '-TimeoutSeconds', str(timeout), '-StableSeconds', str(stable)]
                if write:
                    command.append('-ExerciseWrite')
                started = time.monotonic()
                result = subprocess.run(command, capture_output=True, text=True, timeout=20)
                elapsed = time.monotonic() - started
            return result, requests, elapsed
        finally:
            server.shutdown()
            server.server_close()
            thread.join()

    def test_startup_503_is_followed_by_successful_read_only_probes(self):
        result, requests, _ = self.exercise(lambda count: 503 if count == 1 else 200)
        self.assertEqual(result.returncode, 0, result.stderr)
        self.assertGreaterEqual(sum(path == '/api/declarations' for _, path in requests), 2)
        self.assertEqual({method for method, _ in requests}, {'GET'})
        self.assertEqual({path for _, path in requests}, {
            '/api/declarations', '/api/matches?declarationId=0', '/api/claims', '/api/returns'})

    def test_persistent_503_fails_with_a_bound_and_route_diagnostic(self):
        result, requests, elapsed = self.exercise(lambda _: 503, timeout=1)
        self.assertNotEqual(result.returncode, 0)
        self.assertIn('HTTP 503', result.stderr)
        self.assertIn('apres 1s', result.stderr)
        self.assertLess(elapsed, 8)
        self.assertTrue(all(method == 'GET' for method, _ in requests))

    def test_401_is_not_hidden_by_startup_retries(self):
        result, requests, _ = self.exercise(lambda _: 401)
        self.assertNotEqual(result.returncode, 0)
        self.assertIn('HTTP 401', result.stderr)
        self.assertEqual(requests, [('GET', '/api/declarations')])

    def test_404_is_not_hidden_by_startup_retries(self):
        result, requests, _ = self.exercise(lambda _: 404)
        self.assertNotEqual(result.returncode, 0)
        self.assertIn('HTTP 404', result.stderr)
        self.assertEqual(requests, [('GET', '/api/declarations')])

    def test_connection_loss_is_retried_before_business_operations(self):
        result, requests, _ = self.exercise(lambda count: None if count == 1 else 200)
        self.assertEqual(result.returncode, 0, result.stderr)
        self.assertTrue(all(method == 'GET' for method, _ in requests))

    def test_routes_must_remain_available_for_the_stability_window(self):
        result, requests, elapsed = self.exercise(lambda count: 503 if count == 2 else 200,
                                                timeout=4, stable=1)
        self.assertEqual(result.returncode, 0, result.stderr)
        self.assertGreaterEqual(sum(path == '/api/declarations' for _, path in requests), 4)
        self.assertGreaterEqual(elapsed, 1)

    def test_business_post_is_still_sent_only_once(self):
        result, requests, _ = self.exercise(lambda _: 200, write=True)
        self.assertNotEqual(result.returncode, 0)
        self.assertEqual(requests, [('POST', '/api/declarations')])


if __name__ == '__main__':
    unittest.main()
