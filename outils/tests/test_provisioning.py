import contextlib
import importlib.util
import io
import json
import os
import threading
import unittest
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path
from unittest.mock import patch

ROOT = Path(__file__).resolve().parents[2]
spec = importlib.util.spec_from_file_location('provisioning', ROOT / 'outils/configurer_realm.py')
module = importlib.util.module_from_spec(spec)
spec.loader.exec_module(module)


class ProvisioningTest(unittest.TestCase):
    def test_repeated_setup_changes_only_the_web_client_and_never_logs_credentials(self):
        state = {'exists': False, 'creates': 0, 'updates': 0, 'paths': []}
        class Handler(BaseHTTPRequestHandler):
            def log_message(self, *args):
                pass

            def respond(self, data, code=200):
                body = json.dumps(data).encode()
                self.send_response(code)
                self.send_header('Content-Type', 'application/json')
                self.send_header('Content-Length', str(len(body)))
                self.end_headers()
                self.wfile.write(body)

            def do_POST(self):
                state['paths'].append(('POST', self.path))
                body = self.rfile.read(int(self.headers['Content-Length']))
                if self.path.endswith('/token'):
                    self.respond({'access_token': 'private-test-token'})
                else:
                    client = json.loads(body)
                    self.server.test.assertTrue(client['publicClient'])
                    self.server.test.assertNotIn('secret', client)
                    state['creates'] += 1
                    state['exists'] = True
                    self.respond({}, 201)

            def do_GET(self):
                state['paths'].append(('GET', self.path))
                self.respond([{'id': 'existing-web-id'}] if state['exists'] else [])

            def do_PUT(self):
                state['paths'].append(('PUT', self.path))
                self.rfile.read(int(self.headers['Content-Length']))
                state['updates'] += 1
                self.respond({})

        server = ThreadingHTTPServer(('127.0.0.1', 0), Handler)
        server.test = self
        thread = threading.Thread(target=server.serve_forever, daemon=True)
        thread.start()
        output = io.StringIO()
        try:
            with patch.object(module, 'BASE', 'http://127.0.0.1:' + str(server.server_port)), patch.dict(os.environ, {
                    'KEYCLOAK_ADMIN_PASSWORD': 'private-test-password',
                    'REALM_FILE': str(ROOT / 'infra/keycloak/lostloop-realm.json')}), contextlib.redirect_stdout(output):
                module.main()
                module.main()
            self.assertEqual((state['creates'], state['updates']), (1, 1))
            self.assertTrue(all(path.endswith('/token') or path.startswith('/admin/realms/lostloop/clients')
                                for _, path in state['paths']))
            self.assertNotIn('private-test-password', output.getvalue())
            self.assertNotIn('private-test-token', output.getvalue())
        finally:
            server.shutdown()
            server.server_close()
            thread.join()


if __name__ == '__main__':
    unittest.main()
