async function loadMetrics() {
    const res = await fetch('/api/metrics');
    const data = await res.json();
    const m = data.metrics;
    if (!m) return;

    document.getElementById('total').textContent = m.totalAudited.toLocaleString();
    document.getElementById('throughput').textContent = `${m.throughputCallsPerSec.toLocaleString()} calls/sec`;
    document.getElementById('latency').textContent = `${m.p50Micros} / ${m.p95Micros} / ${m.p99Micros} us`;
    document.getElementById('flagged').textContent = m.violationCount.toLocaleString();

    const list = document.getElementById('breakdown-list');
    list.innerHTML = Object.entries(m.violationBreakdown)
        .map(([k, v]) => `<li><strong>${k}</strong>: ${v.toLocaleString()}</li>`)
        .join('');

    const tbody = document.getElementById('violations-body');
    tbody.innerHTML = data.recentViolations
        .map(r => `<tr><td>${r.callId}</td><td>${r.violations}</td><td>${(r.latencyNanos / 1000).toFixed(2)}</td></tr>`)
        .join('');
}

document.getElementById('audit-btn').addEventListener('click', async () => {
    const lines = document.getElementById('transcript-input').value.trim().split('\n');
    const turns = lines.map((line, idx) => {
        const [speaker, ...rest] = line.split(':');
        return { turnIndex: idx, speaker: speaker.trim(), text: rest.join(':').trim(), timestampMs: Date.now() + idx * 1000 };
    });

    const res = await fetch('/api/audit', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ callId: 'LIVE-' + Date.now(), turns })
    });
    const result = await res.json();
    document.getElementById('audit-output').textContent = JSON.stringify(result, null, 2);
    loadMetrics();
});

loadMetrics();