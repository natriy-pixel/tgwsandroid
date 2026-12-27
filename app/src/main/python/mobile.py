import asyncio
import logging
import os
import certifi

os.environ["SSL_CERT_FILE"] = certifi.where()
logging.disable(logging.INFO)
from proxy import proxy_config, tg_ws_proxy


async def serve(secret, service):
    proxy_config.secret = secret
    proxy_config.pool_size = 1
    stop = asyncio.Event()
    task = asyncio.create_task(tg_ws_proxy._run(stop))
    while not task.done():
        if service.stopping:
            stop.set()
            break
        if tg_ws_proxy._server_instance is not None:
            service.ready = True
        await asyncio.sleep(.2)
    await task


def run(secret, service):
    asyncio.run(serve(secret, service))
