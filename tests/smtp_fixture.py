import asyncio,json,threading
from http.server import BaseHTTPRequestHandler,ThreadingHTTPServer
from email import message_from_bytes,policy
messages=[]
class Handler(BaseHTTPRequestHandler):
 def do_GET(self):
  data=json.dumps(messages[-30:]).encode();self.send_response(200);self.send_header('Content-Type','application/json');self.end_headers();self.wfile.write(data)
 def log_message(self,*args):pass
class SMTP(asyncio.Protocol):
 def connection_made(self,transport):
  self.transport=transport;self.buffer=b'';self.data=False;self.content=[];self.send('220 qa-smtp local')
 def send(self,s):self.transport.write((s+'\r\n').encode())
 def data_received(self,data):
  self.buffer+=data
  while b'\r\n' in self.buffer:
   line,self.buffer=self.buffer.split(b'\r\n',1)
   if self.data:
    if line==b'.':
     msg=message_from_bytes(b'\r\n'.join(self.content),policy=policy.default)
     body=msg.get_body(preferencelist=('plain',)) if msg.is_multipart() else msg
     messages.append({'to':str(msg['To']),'body':body.get_content()})
     self.data=False;self.send('250 accepted')
    else:self.content.append(line)
   else:
    verb=line.split(b' ',1)[0].upper()
    if verb==b'EHLO':self.send('250-qa-smtp');self.send('250 8BITMIME')
    elif verb in (b'HELO',b'MAIL',b'RCPT',b'RSET',b'NOOP'):self.send('250 OK')
    elif verb==b'DATA':self.data=True;self.content=[];self.send('354 end with dot')
    elif verb==b'QUIT':self.send('221 Bye');self.transport.close()
    else:self.send('502 unsupported')
async def main():
 threading.Thread(target=ThreadingHTTPServer(('0.0.0.0',8025),Handler).serve_forever,daemon=True).start()
 server=await asyncio.get_running_loop().create_server(SMTP,'0.0.0.0',1025)
 async with server:await server.serve_forever()
asyncio.run(main())
