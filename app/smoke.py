"""Run from the repository root with PYTHONPATH=.:app/src/main/python."""
import socket
import time
from concurrent.futures import ThreadPoolExecutor
from unittest.mock import patch
import mobile


class Service:
    ready = False
    def onReady(self):
        self.ready = True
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
        mobile.stop()
        thread.result(timeout=10)
    with socket.socket() as sock:
        assert sock.connect_ex(('127.0.0.1', 1443)) != 0


with patch.object(mobile.tg_ws_proxy, 'start_cfproxy_domain_refresh'), ThreadPoolExecutor(1) as pool:
    cycle(pool)
    cycle(pool)
    print("Both start/connect/stop cycles passed")


async def check_modes():
    import asyncio
    from unittest.mock import AsyncMock
    from proxy import proxy_config as c
    ws = mobile.tg_ws_proxy.ws_pool
    mobile.configure('ab' * 16, {})
    with patch.object(ws, '_connect_one', new_callable=AsyncMock) as connect:
        await ws.warmup()
        await asyncio.sleep(0)
        connect.assert_not_called()
        assert not ws._rotating and not ws._refilling
        assert await ws.get(2, False) is connect.return_value
        connect.assert_awaited_once()
        assert not ws._rotating and not ws._refilling
    mobile.configure('cd' * 16, dict(eco=False, pool="2", buffer="512",
        port="2443", dc="2:127.0.0.1", cf=False, h2=False,
        domains="a.example.org b.example.org", workers="c.example.org"))
    assert not c.on_demand and c.pool_size == 2 and c.port == 2443
    assert c.buffer_size == 524288 and c.dc_redirects == {2: "127.0.0.1"}
    assert not c.fallback_cfproxy and not c.h2_enabled
    assert len(c.cfproxy_user_domains) == 2 and c.cfproxy_worker_domains == ["c.example.org"]


mobile.asyncio.run(check_modes())
