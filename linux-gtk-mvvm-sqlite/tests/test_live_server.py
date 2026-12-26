"""Two devices meeting on a real server from this repository, over HTTP. Runs only when TODO_SERVER_URL points at one
(for example `mise run serve` in server-python-fastapi); skipped otherwise."""

import os
from datetime import UTC, datetime

import pytest

from device import Device
from fakes import FakeClock
from todo_app.data import HttpTodoRemoteDataSource

SERVER_URL = os.environ.get("TODO_SERVER_URL")


@pytest.mark.skipif(not SERVER_URL, reason="Set TODO_SERVER_URL to a running server")
async def test_two_devices_meet_on_a_real_server():
    remote, clock = HttpTodoRemoteDataSource(SERVER_URL), FakeClock(datetime.now(UTC).replace(microsecond=0))
    with Device(remote, clock) as phone, Device(remote, clock) as tablet:
        todo = await phone.add("Made on the phone")
        await phone.sync()
        await tablet.sync()
        assert todo in await tablet.list()

        await tablet.rename(todo.id, "Renamed on the tablet")
        await tablet.sync()
        await phone.sync()
        assert "Renamed on the tablet" in [listed.title for listed in await phone.list() if listed.id == todo.id]

        await phone.delete(todo.id)
        await phone.sync()
        await tablet.sync()
        assert todo.id not in [listed.id for listed in await tablet.list()]
