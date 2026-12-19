import pytest
from starlette.applications import Starlette
from starlette.responses import PlainTextResponse
from starlette.routing import Route
from starlette.testclient import TestClient

from pcs_db_mcp import config as config_module, http_app

TOKEN = "t" * 40
PORT = 8765


def make_client(denied=None):
    inner = Starlette(routes=[Route("/mcp", lambda request: PlainTextResponse("inner"), methods=["GET", "POST"])])
    app = http_app.BearerAuth(inner, TOKEN, http_app.default_allowed_hosts(PORT), denied)
    return TestClient(app, base_url=f"http://127.0.0.1:{PORT}")


def auth(token=TOKEN):
    return {"Authorization": f"Bearer {token}"}


def test_valid_token_passes():
    r = make_client().post("/mcp", headers=auth())
    assert r.status_code == 200 and r.text == "inner"


@pytest.mark.parametrize("headers", [
    {}, {"Authorization": "Bearer wrong"}, {"Authorization": "Bearer "}, {"Authorization": TOKEN},
    {"Authorization": f"Basic {TOKEN}"}, {"Authorization": f"Bearer {TOKEN}x"}, {"Authorization": f"Bearer {TOKEN[:-1]}"},
])
def test_bad_or_missing_token_is_401(headers):
    r = make_client().post("/mcp", headers=headers)
    assert r.status_code == 401 and r.headers["www-authenticate"] == "Bearer"
    assert "inner" not in r.text


def test_token_check_applies_to_every_path_and_method():
    c = make_client()
    assert c.get("/anything").status_code == 401
    assert c.get("/mcp").status_code == 401


def test_host_not_in_allow_list_is_403():
    r = make_client().post("/mcp", headers={**auth(), "Host": "evil.example:8765"})
    assert r.status_code == 403


def test_docker_host_is_allowed():
    r = make_client().post("/mcp", headers={**auth(), "Host": f"host.docker.internal:{PORT}"})
    assert r.status_code == 200


def test_browser_origin_is_403_even_with_token():
    r = make_client().post("/mcp", headers={**auth(), "Origin": "http://evil.example"})
    assert r.status_code == 403


def test_denials_are_reported():
    seen = []
    make_client(lambda reason, scope: seen.append(reason)).post("/mcp")
    assert seen == ["unauthorized"]


def cfg(**http):
    return config_module.parse({"connection": {"database": "pcs", "user": "u", "password": "p"}, "http": http})


def test_check_settings_accepts_safe_config():
    http_app.check_settings(cfg(token=TOKEN))


@pytest.mark.parametrize("http", [{}, {"token": "short"}, {"token": "x" * 31}])
def test_check_settings_requires_long_token(http):
    with pytest.raises(RuntimeError, match="token"):
        http_app.check_settings(cfg(**http))


@pytest.mark.parametrize("host", ["0.0.0.0", "192.168.1.5", "::", "example.com"])
def test_check_settings_refuses_non_loopback(host):
    with pytest.raises(RuntimeError, match="loopback"):
        http_app.check_settings(cfg(token=TOKEN, host=host))


def test_non_loopback_needs_explicit_opt_in():
    http_app.check_settings(cfg(token=TOKEN, host="0.0.0.0", allow_non_loopback=True))


@pytest.mark.parametrize("host", ["127.0.0.1", "localhost", "::1", "127.0.0.2"])
def test_loopback_detection(host):
    assert http_app.is_loopback(host)


def test_token_not_in_repr():
    assert TOKEN not in repr(cfg(token=TOKEN))
