import asyncio
import json
import logging
import os
import certifi

os.environ["SSL_CERT_FILE"] = certifi.where()
logging.disable(logging.INFO)
from proxy.config import stop_cfproxy_domain_refresh
from proxy import proxy_config, tg_ws_proxy, parse_dc_ip_list, coerce_domain_list


def configure(secret, settings):
    c = proxy_config
    c.secret = secret
    c.port = int(settings.get("port", 1443))
    c.on_demand = settings.get("eco", True)
    c.pool_size = 0 if c.on_demand else int(settings.get("pool", 1))
    c.buffer_size = int(settings.get("buffer", 256)) * 1024
    c.fallback_cfproxy = settings.get("cf", True)
    c.cfproxy_h2_media = settings.get("h2", True)
    c.cfproxy_user_domains = coerce_domain_list(settings.get("domains", ""))
    c.cfproxy_worker_domains = coerce_domain_list(settings.get("workers", ""))
    c.dc_redirects = parse_dc_ip_list(settings.get(
        "dc", "2:149.154.167.220 4:149.154.167.220").split())
    tg_ws_proxy.LISTENER_CHECK_INTERVAL = 60 if c.on_demand else 5


_session = None


def stop():
    if _session:
        loop, event = _session
        if not loop.is_closed():
            loop.call_soon_threadsafe(event.set)


async def serve(service):
    global _session
    event = asyncio.Event()
    _session = asyncio.get_running_loop(), event
    try:
        if not service.stopping:
            await tg_ws_proxy._run(event, service.onReady)
    finally:
        stop_cfproxy_domain_refresh()
        _session = None


def run(secret, service, settings="{}"):
    configure(secret, json.loads(settings))
    asyncio.run(serve(service))
