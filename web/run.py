"""本地启动入口：python run.py [--host 127.0.0.1] [--port 8000]"""

import argparse

import uvicorn

parser = argparse.ArgumentParser()
parser.add_argument("--host", default="127.0.0.1")
parser.add_argument("--port", type=int, default=8000)
parser.add_argument("--reload", action="store_true")
args = parser.parse_args()

if __name__ == "__main__":
    uvicorn.run("server.main:app", host=args.host, port=args.port, reload=args.reload)
