#!/usr/bin/env python3
"""Serveur SMTP de capture pour les tests : écrit chaque message reçu dans $OUT/mailN.eml.
Usage : OUT=/tmp/mails SMTP_PORT=25 python3 tests/smtp_sink.py   (port 25 par défaut)
"""
import os
import socketserver
OUT = os.environ["OUT"]; n = [0]
class H(socketserver.StreamRequestHandler):
    def w(self, s): self.wfile.write((s + "\r\n").encode())
    def handle(self):
        self.w("220 sink ESMTP"); data = False; buf = []
        for raw in self.rfile:
            line = raw.decode("utf-8", "replace").rstrip("\r\n")
            if data:
                if line == ".":
                    n[0] += 1
                    os.makedirs(OUT, exist_ok=True)  # le dossier peut avoir été vidé entre deux exécutions
                    open(f"{OUT}/mail{n[0]}.eml", "w").write("\n".join(buf))
                    data = False
                    buf = []
                    self.w("250 OK")
                else: buf.append(line[1:] if line.startswith("..") else line)
                continue
            c = line.upper()
            if c.startswith("EHLO") or c.startswith("HELO"): self.w("250 sink")
            elif c.startswith("DATA"): data = True; self.w("354 go")
            elif c.startswith("QUIT"): self.w("221 bye"); return
            else: self.w("250 OK")
socketserver.ThreadingTCPServer.allow_reuse_address = True
os.makedirs(OUT, exist_ok=True)
socketserver.ThreadingTCPServer((os.environ.get("SMTP_HOST", "127.0.0.1"), int(os.environ.get("SMTP_PORT", "25"))), H).serve_forever()
