"use strict";

const assert = require("node:assert/strict");
const fs = require("node:fs");
const vm = require("node:vm");

const source = fs.readFileSync("app/src/main/assets/engine/engine-host.js", "utf8");
const events = [];
let workerInstance;

const bridge = {
  onRuntimeReady() { events.push(["ready"]); },
  onEngineLine(line) { events.push(["line", line]); },
  onRuntimeError(message) { events.push(["error", message]); },
};

class MockWorker {
  constructor(url) {
    this.url = String(url);
    this.sent = [];
    this.terminated = false;
    workerInstance = this;
  }
  postMessage(command) {
    if (this.terminated) throw new Error("worker terminated");
    this.sent.push(String(command));
  }
  terminate() { this.terminated = true; }
}

const window = {
  location: { href: "https://appassets.androidplatform.net/assets/engine/index.html" },
  CaturBridge: bridge,
};

vm.runInNewContext(source, { window, Worker: MockWorker, URL, Array, String, Object, Error });
assert.equal(events[0][0], "ready", "bridge must announce runtime initialization");
assert.equal(workerInstance.url, "https://appassets.androidplatform.net/assets/engine/stockfish-19-lite-single.js");

window.CaturUci.send("uci");
assert.deepEqual(workerInstance.sent, ["uci"], "UCI command must be forwarded to the worker");

workerInstance.onmessage({ data: "uciok" });
assert.deepEqual(events[1], ["line", "uciok"], "worker output must be forwarded to Kotlin bridge");

let prevented = false;
workerInstance.onerror({ message: "simulated worker error", preventDefault() { prevented = true; } });
assert.equal(prevented, true, "worker error should be handled");
assert.deepEqual(events[2], ["error", "simulated worker error"]);

window.CaturUci.terminate();
assert.equal(workerInstance.terminated, true, "runtime termination must stop the worker");

console.log("Worker bridge smoke test passed");
