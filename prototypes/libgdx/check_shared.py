"""Exercise the packaged M4 host with two independent loopback connections."""
import argparse
from concurrent.futures import ThreadPoolExecutor
from contextlib import ExitStack
import os
from pathlib import Path
import socket
import struct
import subprocess
import tempfile
from threading import Barrier

PACKAGE = Path(__file__).resolve().parent / "build/desktop"


def exchange(peer, action, intent):
    peer.sendall(struct.pack(">Bi", action, intent))
    data = bytearray()
    while len(data) < 16:
        chunk = peer.recv(16 - len(data))
        if not chunk:
            raise RuntimeError("Host closed mid-snapshot")
        data.extend(chunk)
    return struct.unpack(">4i", data)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--jdk", type=Path)
    parser.add_argument("--rendered", action="store_true", help="also open two graphical clients and verify terrain pixels")
    args = parser.parse_args()
    java = args.jdk / "bin/java" if args.jdk else "java"
    cp = os.pathsep.join(map(str, (PACKAGE / "first-trip-1.0.jar", PACKAGE / "dependency/*")))
    command = [java, "-cp", cp, "TripDesktop"]
    with ExitStack() as stack:
        host = stack.enter_context(subprocess.Popen([*command, "--host", "0"], stdout=subprocess.PIPE, text=True))
        stack.callback(host.kill)
        port = int(host.stdout.readline().removeprefix("Hosting on port "))
        peers = [stack.enter_context(socket.create_connection(("localhost", port), timeout=5)) for _ in range(2)]
        for number, peer in enumerate(peers, start=1):
            assert peer.recv(1) == bytes([number])
            assert exchange(peer, 0, 0) == (2, 2, 0, 0)
        ready = Barrier(2)
        def race(peer):
            ready.wait(timeout=5)
            return exchange(peer, 1, 1)
        with ThreadPoolExecutor(2) as workers:
            first, second = workers.map(race, peers)
        assert first == second and first[:2] == (0, 2) and sorted(first[2:]) == [0, 1], (first, second)
        loser = first[2:].index(0)
        assert exchange(peers[loser], 2, 1) == first, "Reused intent mined the other block"
        assert exchange(peers[loser], 2, 2) == (0, 0, 1, 1)
        assert exchange(peers[1-loser], 0, 0) == (0, 0, 1, 1)
        for peer in peers:
            peer.close()
        assert host.wait(timeout=5) == 0

    # Use the same interactive client entry point that players launch.
    with ExitStack() as stack:
        host = stack.enter_context(subprocess.Popen([*command, "--host", "0"], stdout=subprocess.PIPE, text=True))
        stack.callback(host.kill)
        port = host.stdout.readline().split()[-1]
        for player, inputs, expected in [
                (1, "west\nquit\n", "West Air | East Amber | Amber P1 1 P2 0"),
                (2, "west\neast\nquit\n", "West Air | East Air | Amber P1 1 P2 1")]:
            run = subprocess.run([*command, "--join", port], input=inputs, text=True,
                                 capture_output=True, check=True, timeout=10)
            assert f"Player {player}." in run.stdout and expected in run.stdout, run.stdout
        assert host.wait(timeout=5) == 0
    print("Two-client contention, per-player retries, shared state and packaged console clients passed.")

    if args.rendered:
        with tempfile.TemporaryDirectory() as folder, ExitStack() as stack:
            javac = args.jdk / "bin/javac" if args.jdk else "javac"
            test = Path(__file__).resolve().parents[2] / "tests/SharedDesktopCheck.java"
            subprocess.run([javac, "--release", "21", "-cp", cp, "-d", folder, test], check=True)
            host = stack.enter_context(subprocess.Popen([*command, "--host", "0"], stdout=subprocess.PIPE, text=True))
            stack.callback(host.kill)
            port = host.stdout.readline().split()[-1]
            clients = []
            for _ in range(2):
                client = stack.enter_context(subprocess.Popen([java, "--enable-native-access=ALL-UNNAMED",
                    "-cp", os.pathsep.join((folder,cp)), "SharedDesktopCheck", port, folder]))
                stack.callback(client.kill)
                clients.append(client)
            for client in clients:
                if client.wait(timeout=60):
                    raise RuntimeError("Shared graphical client failed")
            assert host.wait(timeout=5) == 0 and (Path(folder) / "moved").exists()
        print("Both graphical clients displayed the remote terrain edit, independent packs and host movement.")


if __name__ == "__main__":
    main()
