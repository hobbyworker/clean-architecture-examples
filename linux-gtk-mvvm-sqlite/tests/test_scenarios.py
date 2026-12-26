"""The app scenarios of spec/scenarios.md (A1–A12).

A `Device` is one copy of the app with its own database; the devices of a test share one in-memory server and one
clock.
"""

import asyncio
from datetime import timedelta
from pathlib import Path

import pytest

from device import Device
from fakes import FakeClock, FakeTodoServer
from todo_app.domain import InvalidTitle, SyncFailed


@pytest.fixture
def server() -> FakeTodoServer:
    return FakeTodoServer()


@pytest.fixture
def clock() -> FakeClock:
    return FakeClock()


@pytest.fixture
def phone(server: FakeTodoServer, clock: FakeClock):
    with Device(server, clock) as device:
        yield device


@pytest.fixture
def tablet(server: FakeTodoServer, clock: FakeClock):
    with Device(server, clock) as device:
        yield device


async def test_a1_an_added_todo_is_on_top_at_once_and_pending(phone: Device):
    await phone.add("First")
    second = await phone.add("Second")
    assert await phone.titles() == ["Second", "First"]
    assert second in await phone.local.pending()


async def test_a2_a_blank_title_saves_nothing(phone: Device):
    with pytest.raises(InvalidTitle):
        await phone.add(" \n ")
    assert await phone.list() == []
    assert await phone.local.pending() == []


async def test_a3_rename_mark_done_and_delete_show_at_once(phone: Device):
    milk = await phone.add("Buy milk")
    bread = await phone.add("Buy bread")
    await phone.rename(milk.id, "Buy oat milk")
    await phone.set_done(milk.id, True)
    await phone.delete(bread.id)
    assert [(todo.title, todo.is_done) for todo in await phone.list()] == [("Buy oat milk", True)]


async def test_a4_changes_wait_for_the_server(phone: Device, server: FakeTodoServer):
    server.reachable = False
    todo = await phone.add("Buy milk")
    with pytest.raises(SyncFailed):
        await phone.sync()
    assert await phone.local.pending() == [todo]

    server.reachable = True
    await phone.sync()
    assert await phone.local.pending() == []
    assert server.stored[todo.id] == todo


async def test_a5_another_device_sees_the_todo_after_syncing(phone: Device, tablet: Device):
    await phone.add("Buy milk")
    await phone.sync()
    await tablet.sync()
    assert await tablet.titles() == ["Buy milk"]


async def test_a6_the_change_the_server_receives_last_wins(phone: Device, tablet: Device, server: FakeTodoServer):
    todo = await phone.add("Buy milk")
    await phone.sync()
    await tablet.sync()

    server.reachable = False
    await phone.rename(todo.id, "From the phone")
    await tablet.rename(todo.id, "From the tablet")
    server.reachable = True
    await phone.sync()
    await tablet.sync()
    await phone.sync()

    assert await phone.titles() == ["From the tablet"]
    assert await tablet.titles() == ["From the tablet"]


async def test_a7_a_pull_does_not_overwrite_a_pending_change(phone: Device, server: FakeTodoServer):
    todo = await phone.add("Buy milk")
    await phone.sync()
    await phone.rename(todo.id, "Changed here")

    # The server sends an older version of the same to-do while the change here is still pending.
    await phone.local.apply([todo], 1)
    assert await phone.titles() == ["Changed here"]

    await phone.sync()
    assert server.stored[todo.id].title == "Changed here"


async def test_a8_a_sync_that_fails_while_pulling_loses_nothing(phone: Device, server: FakeTodoServer):
    todo = await phone.add("Buy milk")
    await phone.sync()
    cursor = await phone.local.cursor()

    await phone.rename(todo.id, "Buy oat milk")
    server.fail_next_pull = True
    with pytest.raises(SyncFailed):
        await phone.sync()

    assert await phone.local.cursor() == cursor
    assert server.stored[todo.id].title == "Buy oat milk"
    await phone.sync()
    assert await phone.local.cursor() > cursor


async def test_a9_a_change_made_while_sending_stays_pending(phone: Device, server: FakeTodoServer):
    todo = await phone.add("Buy milk")
    server.during_next_push = lambda: phone.rename(todo.id, "Changed while sending")
    await phone.sync()
    assert [pending.title for pending in await phone.local.pending()] == ["Changed while sending"]
    assert await phone.titles() == ["Changed while sending"]

    await phone.sync()
    assert server.stored[todo.id].title == "Changed while sending"
    assert await phone.local.pending() == []


async def test_a9_a_change_in_the_same_millisecond_stays_pending_too(server: FakeTodoServer):
    with Device(server, FakeClock(step=timedelta(0))) as device:
        todo = await device.add("Buy milk")

        server.during_next_push = lambda: device.rename(todo.id, "Changed while sending")
        await device.sync()
        assert [pending.title for pending in await device.local.pending()] == ["Changed while sending"]

        server.during_next_push = lambda: device.set_done(todo.id, True)
        await device.sync()
        assert [pending.is_done for pending in await device.local.pending()] == [True]

        server.during_next_push = lambda: device.delete(todo.id)
        await device.sync()
        assert [pending.deleted for pending in await device.local.pending()] == [True]

        await device.sync()
        assert server.stored[todo.id].deleted
        assert await device.local.pending() == []


async def test_a_sync_called_while_one_runs_joins_it(phone: Device, server: FakeTodoServer):
    await phone.add("Buy milk")
    pushing, release = asyncio.Event(), asyncio.Event()

    async def hold() -> None:
        pushing.set()
        await release.wait()

    server.during_next_push = hold
    async with asyncio.timeout(10), asyncio.TaskGroup() as syncs:
        syncs.create_task(phone.sync())
        await pushing.wait()
        syncs.create_task(phone.sync())
        await asyncio.sleep(0)
        release.set()

    assert server.push_sizes == [1]
    assert await phone.local.pending() == []


async def test_a10_the_list_and_the_pending_marks_survive_a_restart(
    server: FakeTodoServer, clock: FakeClock, tmp_path: Path
):
    with Device(server, clock, tmp_path / "Todo.db") as first:
        todo = await first.add("Buy milk")
    with Device(server, clock, tmp_path / "Todo.db") as reopened:
        assert await reopened.list() == [todo]
        assert await reopened.local.pending() == [todo]


async def test_a11_more_than_one_push_carries_goes_in_several(phone: Device, server: FakeTodoServer):
    for number in range(501):
        await phone.add(f"To-do {number + 1}")
    await phone.sync()
    assert server.push_sizes == [500, 1]
    assert len(server.stored) == 501
    assert await phone.local.pending() == []


async def test_a12_a_deletion_reaches_the_other_device(phone: Device, tablet: Device, server: FakeTodoServer):
    todo = await phone.add("Buy milk")
    await phone.sync()
    await tablet.sync()

    await phone.delete(todo.id)
    assert [pending.deleted for pending in await phone.local.pending()] == [True]
    await phone.sync()
    await tablet.sync()

    assert server.stored[todo.id].deleted
    assert await tablet.list() == []


async def test_an_observer_is_sent_the_list_after_every_write(phone: Device):
    lists = phone.local.observe()
    async with asyncio.timeout(10):
        assert await anext(lists) == []
        todo = await phone.add("Buy milk")
        assert await anext(lists) == [todo]
    await lists.aclose()
