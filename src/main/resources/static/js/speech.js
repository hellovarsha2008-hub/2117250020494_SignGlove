/**
 * Browser Web Speech API Module (Text-to-Speech & Speech-to-Text)
 * Operates purely client-side; all ML & recognition stay on the Java backend.
 */

class SpeechController {
    constructor() {
        this.synth = window.speechSynthesis;
        this.voices = [];
        this.recognition = null;
        this.isListening = false;
        this.initTTS();
        this.initSTT();
    }

    initTTS() {
        if (!this.synth) {
            console.warn('SpeechSynthesis is not supported in this browser.');
            return;
        }

        const populateVoices = () => {
            this.voices = this.synth.getVoices();
            const voiceSelect = document.getElementById('tts-voice-select');
            if (voiceSelect) {
                voiceSelect.innerHTML = '';
                this.voices.forEach((voice, i) => {
                    const opt = document.createElement('option');
                    opt.value = i;
                    opt.textContent = `${voice.name} (${voice.lang})`;
                    if (voice.default || voice.lang.startsWith('en')) {
                        opt.selected = true;
                    }
                    voiceSelect.appendChild(opt);
                });
            }
        };

        populateVoices();
        if (speechSynthesis.onvoiceschanged !== undefined) {
            speechSynthesis.onvoiceschanged = populateVoices;
        }
    }

    speak(text, options = {}) {
        if (!this.synth || !text) return;

        // Cancel any ongoing speech
        this.synth.cancel();

        const utterance = new SpeechSynthesisUtterance(text);
        const voiceSelect = document.getElementById('tts-voice-select');
        if (voiceSelect && this.voices[voiceSelect.value]) {
            utterance.voice = this.voices[voiceSelect.value];
        }

        utterance.rate = options.rate || parseFloat(document.getElementById('tts-rate')?.value || 1.0);
        utterance.pitch = options.pitch || parseFloat(document.getElementById('tts-pitch')?.value || 1.0);
        utterance.lang = options.lang || 'en-US';

        this.synth.speak(utterance);
    }

    stopSpeaking() {
        if (this.synth) {
            this.synth.cancel();
        }
    }

    initSTT() {
        const SpeechRecognition = window.SpeechRecognition || window.webkitSpeechRecognition;
        if (!SpeechRecognition) {
            console.warn('SpeechRecognition is not supported in this browser.');
            const warningEl = document.getElementById('stt-unsupported-warning');
            if (warningEl) warningEl.style.display = 'block';
            return;
        }

        this.recognition = new SpeechRecognition();
        this.recognition.continuous = true;
        this.recognition.interimResults = true;
        this.recognition.lang = 'en-US';

        this.recognition.onstart = () => {
            this.isListening = true;
            this.updateSttButtonState(true);
        };

        this.recognition.onresult = (event) => {
            let interimTranscript = '';
            let finalTranscript = '';

            for (let i = event.resultIndex; i < event.results.length; ++i) {
                if (event.results[i].isFinal) {
                    finalTranscript += event.results[i][0].transcript;
                } else {
                    interimTranscript += event.results[i][0].transcript;
                }
            }

            if (finalTranscript) {
                this.addConversationReply(finalTranscript);
            }

            const liveCaption = document.getElementById('stt-live-caption');
            if (liveCaption) {
                liveCaption.textContent = interimTranscript || 'Listening for speech...';
            }
        };

        this.recognition.onerror = (event) => {
            console.error('Speech recognition error:', event.error);
            this.isListening = false;
            this.updateSttButtonState(false);
        };

        this.recognition.onend = () => {
            this.isListening = false;
            this.updateSttButtonState(false);
        };
    }

    toggleListening() {
        if (!this.recognition) {
            alert('Microphone speech recognition is not supported in this browser. Please use Chrome or Edge.');
            return;
        }

        if (this.isListening) {
            this.recognition.stop();
        } else {
            this.recognition.start();
        }
    }

    updateSttButtonState(listening) {
        const btn = document.getElementById('btn-toggle-mic');
        const badge = document.getElementById('stt-mic-badge');
        if (btn) {
            btn.textContent = listening ? '🛑 Stop Microphone' : '🎙️ Start Microphone (Capture Reply)';
            btn.className = listening ? 'btn btn-danger' : 'btn btn-primary';
        }
        if (badge) {
            badge.textContent = listening ? 'LISTENING (MIC ACTIVE)' : 'MIC IDLE';
            badge.className = listening ? 'badge badge-hardware' : 'badge badge-disconnected';
        }
    }

    addConversationReply(text) {
        const chatBox = document.getElementById('conversation-log');
        if (!chatBox) return;

        const row = document.createElement('div');
        row.style.cssText = 'background: #ffffff; border: 1px solid #e2e8f0; border-radius: 8px; padding: 12px 16px; margin-bottom: 10px; display: flex; flex-direction: column; gap: 4px;';
        
        const timestamp = new Date().toLocaleTimeString([], { hour: '2-digit', minute: '2-digit', second: '2-digit' });
        row.innerHTML = `
            <div style="font-size: 0.78rem; font-weight: 700; color: #0284c7;">SPOKEN REPLY (${timestamp})</div>
            <div style="font-size: 1.1rem; color: #1e293b; font-weight: 500;">"${text.trim()}"</div>
        `;
        chatBox.appendChild(row);
        chatBox.scrollTop = chatBox.scrollHeight;
    }
}

window.speechController = new SpeechController();
