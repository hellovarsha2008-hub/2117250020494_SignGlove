/**
 * Live Translation & Sentence Builder Client
 */

let isTranslating = true;
let currentSentenceText = "";

function setupTranslationListeners() {
    if (!window.signGloveSocket) return;

    window.signGloveSocket.on('gestureEvent', (event) => {
        if (!isTranslating) return;

        // Instantaneous word feedback
        const wordDisplay = document.getElementById('live-word-text');
        const confText = document.getElementById('live-confidence-text');
        const confBar = document.getElementById('live-confidence-bar');
        const stabilityBadge = document.getElementById('stability-badge');

        if (wordDisplay) {
            wordDisplay.textContent = event.displayLabel || event.gesture;
        }

        const pct = Math.round(event.confidence * 100);
        if (confText) confText.textContent = `${pct}% confidence`;
        if (confBar) confBar.style.width = `${pct}%`;

        if (stabilityBadge) {
            if (event.stable) {
                stabilityBadge.textContent = 'STABLE GESTURE DETECTED';
                stabilityBadge.className = 'badge badge-hardware';
                // Trigger auto-addition to sentence when passing stability gate
                if (event.gesture && event.gesture !== 'UNKNOWN') {
                    appendWordToSentence(event.displayLabel || event.gesture);
                }
            } else {
                stabilityBadge.textContent = 'ANALYZING HAND SHAPE...';
                stabilityBadge.className = 'badge badge-ready';
            }
        }
    });

    window.signGloveSocket.on('deviceStatus', (status) => {
        const devBadge = document.getElementById('glove-status-pill');
        if (devBadge) {
            devBadge.textContent = `${status.source} GLOVE (${status.status})`;
            devBadge.className = status.source === 'HARDWARE' ? 'badge badge-hardware' : 'badge badge-simulated';
        }
    });
}

function appendWordToSentence(word) {
    fetch('/api/translation/sentence/add', {
        method: 'POST',
        headers: {
            'Content-Type': 'application/json',
            'X-CSRF-TOKEN': getCsrfToken()
        },
        body: JSON.stringify({ word: word })
    })
    .then(res => res.json())
    .then(data => {
        currentSentenceText = data.sentence;
        renderSentence();
    })
    .catch(err => console.error('Error adding word to sentence:', err));
}

function backspaceSentence() {
    fetch('/api/translation/sentence/backspace', {
        method: 'POST',
        headers: {
            'X-CSRF-TOKEN': getCsrfToken()
        }
    })
    .then(res => res.json())
    .then(data => {
        currentSentenceText = data.sentence;
        renderSentence();
    });
}

function clearSentence() {
    fetch('/api/translation/sentence/clear', {
        method: 'POST',
        headers: {
            'X-CSRF-TOKEN': getCsrfToken()
        }
    })
    .then(res => res.json())
    .then(data => {
        currentSentenceText = "";
        renderSentence();
    });
}

function saveSentenceToHistory() {
    if (!currentSentenceText || currentSentenceText.trim().length === 0) {
        alert("Sentence is empty. Form gestures or type words first.");
        return;
    }

    fetch('/api/translation/sentence/save', {
        method: 'POST',
        headers: {
            'Content-Type': 'application/json',
            'X-CSRF-TOKEN': getCsrfToken()
        },
        body: JSON.stringify({
            sentence: currentSentenceText,
            inputSource: 'SIMULATED',
            averageConfidence: 0.92
        })
    })
    .then(res => res.json())
    .then(data => {
        alert("Sentence successfully saved to Translation History!");
        clearSentence();
    });
}

function speakCurrentSentence() {
    if (window.speechController && currentSentenceText) {
        window.speechController.speak(currentSentenceText);
    }
}

function renderSentence() {
    const board = document.getElementById('sentence-display');
    if (board) {
        board.textContent = currentSentenceText || "Waiting for gestures to form a sentence...";
        board.style.color = currentSentenceText ? '#1e293b' : '#94a3b8';
    }
}

function getCsrfToken() {
    const meta = document.querySelector('meta[name="_csrf"]');
    return meta ? meta.getAttribute('content') : '';
}

window.addEventListener('DOMContentLoaded', () => {
    setupTranslationListeners();

    const btnBack = document.getElementById('btn-backspace');
    if (btnBack) btnBack.addEventListener('click', backspaceSentence);

    const btnClear = document.getElementById('btn-clear');
    if (btnClear) btnClear.addEventListener('click', clearSentence);

    const btnSave = document.getElementById('btn-save');
    if (btnSave) btnSave.addEventListener('click', saveSentenceToHistory);

    const btnSpeak = document.getElementById('btn-speak');
    if (btnSpeak) btnSpeak.addEventListener('click', speakCurrentSentence);
});
