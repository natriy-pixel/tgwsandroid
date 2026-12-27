"""Run from the repository root with PYTHONPATH=.:app/src/main/python."""
import socket
import time
from concurrent.futures import ThreadPoolExecutor
from unittest.mock import patch
import mobile


class Service:
    ready = False
    stopping = False


def cycle(pool):
    service = Service()
    thread = pool.submit(mobile.run, '12' * 16, service)
    try:
        for _ in range(100):
            if thread.done():
                thread.result()
                raise RuntimeError("Proxy exited early")
            if service.ready:
                break
            time.sleep(.1)
        else:
            raise TimeoutError("Listener was not started")
        with socket.create_connection(('127.0.0.1', 1443), timeout=2):
            pass
    finally:
        service.stopping = True
        thread.result(timeout=10)
    with socket.socket() as sock:
        assert sock.connect_ex(('127.0.0.1', 1443)) != 0


with patch.object(mobile.tg_ws_proxy, 'start_cfproxy_domain_refresh'), ThreadPoolExecutor(1) as pool:
    cycle(pool)
    cycle(pool)
    print("Both start/connect/stop cycles passed")
