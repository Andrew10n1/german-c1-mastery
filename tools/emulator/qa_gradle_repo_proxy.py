"""Private CONNECT-only proxy for the disposable Gradle build UID on this QA runner."""
import select
import socket
import socketserver
import sys
from pathlib import Path

# Exact official repository names and their official redirect/CDN endpoints.
HOSTS = frozenset({
    'plugins.gradle.org', 'plugins-artifacts.gradle.org',
    'repo.maven.apache.org', 'repo1.maven.org',
    'dl.google.com', 'maven.google.com',
})


class Tunnel(socketserver.StreamRequestHandler):
    def handle(self):
        self.connection.settimeout(15)
        try:
            request = self.rfile.readline(8192).decode('ascii').split()
            count = 0
            while True:
                header = self.rfile.readline(8192)
                count += len(header)
                if count > 32768 or not header:
                    return
                if not header.strip():
                    break
            if len(request) != 3 or request[0] != 'CONNECT':
                self.wfile.write(b'HTTP/1.1 405 Method Not Allowed\r\n\r\n')
                return
            host, sep, port = request[1].partition(':')
            if not sep or port != '443' or host.lower() not in HOSTS:
                self.wfile.write(b'HTTP/1.1 403 Forbidden\r\n\r\n')
                return
            with socket.create_connection((host.lower(), 443), timeout=15) as upstream:
                self.wfile.write(b'HTTP/1.1 200 Connection Established\r\n\r\n')
                self.connection.settimeout(60)
                upstream.settimeout(60)
                while True:
                    readers, _, _ = select.select([self.connection, upstream], [], [], 60)
                    if not readers:
                        return
                    for src in readers:
                        data = src.recv(65536)
                        if not data:
                            return
                        (upstream if src is self.connection else self.connection).sendall(data)
        except (OSError, UnicodeError):
            return


class Server(socketserver.ThreadingTCPServer):
    daemon_threads = True


with Server(('127.0.0.1', int(sys.argv[1])), Tunnel) as server:
    Path(sys.argv[2]).touch()
    server.serve_forever()
