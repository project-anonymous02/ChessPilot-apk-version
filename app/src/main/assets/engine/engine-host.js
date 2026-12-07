(() => {
  "use strict";
  let worker = null;

  function reportError(error) {
    const message = error && error.message ? error.message : String(error);
    try { window.CaturBridge.onRuntimeError(message); } catch (_) {}
  }

  try {
    const workerUrl = new URL("stockfish-19-lite-single.js", window.location.href);
    worker = new Worker(workerUrl);
    worker.onmessage = (event) => {
      const line = Array.isArray(event.data) ? event.data.join("") : String(event.data);
      window.CaturBridge.onEngineLine(line);
    };
    worker.onerror = (event) => {
      event.preventDefault();
      reportError(event.message || "Stockfish worker failed to load");
    };
    worker.onmessageerror = () => reportError("Could not decode a worker message");

    window.CaturUci = Object.freeze({
      send(command) {
        if (!worker) throw new Error("Stockfish worker is not running");
        worker.postMessage(String(command));
      },
      terminate() {
        if (worker) worker.terminate();
        worker = null;
      }
    });
    window.CaturBridge.onRuntimeReady();
  } catch (error) {
    reportError(error);
  }
})();
