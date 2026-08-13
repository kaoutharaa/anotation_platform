// Auto-dismiss alerts after 5 seconds
document.addEventListener('DOMContentLoaded', function () {
    setTimeout(() => {
        document.querySelectorAll('.alert').forEach(el => {
            el.style.transition = 'opacity 0.5s ease';
            el.style.opacity = '0';
            setTimeout(() => el.remove(), 500);
        });
    }, 5000);

    // Tooltip on stat cards
    document.querySelectorAll('.stat-card').forEach(card => {
        card.style.cursor = 'default';
    });

    // Polling for RUNNING training histories
    const runningBadges = document.querySelectorAll('.badge-warning');
    runningBadges.forEach(badge => {
        if (badge.textContent.trim() === 'RUNNING') {
            const row = badge.closest('tr');
            if (row) {
                const id = row.dataset.historyId;
                if (id) startPolling(id, badge);
            }
        }
    });
});

function startPolling(historyId, badgeEl) {
    const interval = setInterval(() => {
        fetch('/admin/training/' + historyId)
            .then(r => r.json())
            .then(data => {
                if (data.status && data.status !== 'RUNNING') {
                    badgeEl.textContent = data.status;
                    badgeEl.className = 'badge ' + (data.status === 'COMPLETED' ? 'badge-success' : 'badge-danger');
                    clearInterval(interval);
                    // Update metrics in table
                    const row = badgeEl.closest('tr');
                    if (row) {
                        const cells = row.querySelectorAll('td');
                        if (cells[2] && data.accuracy) {
                            cells[2].textContent = (data.accuracy * 100).toFixed(2) + '%';
                        }
                        if (cells[3] && data.f1Score) {
                            cells[3].textContent = parseFloat(data.f1Score).toFixed(4);
                        }
                    }
                }
            })
            .catch(() => clearInterval(interval));
    }, 3000);
}

// Confirm destructive actions
document.querySelectorAll('form[onsubmit]').forEach(form => {
    // Already handled inline
});
