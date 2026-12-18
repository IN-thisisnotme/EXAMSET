package com.example.util

internal fun interactiveCbtScript(examDataJsonLiteral: String, safeRoll: String): String = """
        const EXAM_DATA = $examDataJsonLiteral;
        const STORAGE_KEY = 'CBT_SESSION_' + (EXAM_DATA.meta.bookletNumber || 'DEFAULT');

        let candidateName = 'Candidate';
        let candidateRoll = EXAM_DATA.meta.rollNumber || '$safeRoll';
        let currentIndex = 0;
        let answers = {};
        let reviewStatus = {};
        let visitedStatus = {};
        let pendingAnswer = '';
        let isSavingNext = false;
        let timeRemaining = (EXAM_DATA.meta.durationMinutes || 60) * 60;
        let timerInterval = null;
        let examStarted = false;
        let isSubmitted = false;
        let activeFilter = 'ALL';
        let tabSwitchCount = 0;
        let currentFontScale = 1.0;

        // On DOM ready: check if previous session can be recovered
        window.addEventListener('DOMContentLoaded', () => {
            initPaletteGrid();
            initQuestionPaperModal();
            setupKeyboardShortcuts();
            setupTabSwitchMonitor();

            // Try recovery from sessionStorage
            const savedSession = sessionStorage.getItem(STORAGE_KEY);
            if (savedSession) {
                try {
                    const data = JSON.parse(savedSession);
                    if (data && !data.isSubmitted) {
                        candidateName = data.candidateName || 'Candidate';
                        candidateRoll = data.candidateRoll || '$safeRoll';
                        answers = data.answers || {};
                        reviewStatus = data.reviewStatus || {};
                        visitedStatus = data.visitedStatus || {};
                        timeRemaining = data.timeRemaining || timeRemaining;
                        tabSwitchCount = data.tabSwitchCount || 0;

                        document.getElementById('cand-name-input').value = candidateName;
                        document.getElementById('cand-roll-input').value = candidateRoll;
                        document.getElementById('rules-agree-check').checked = true;
                        document.getElementById('btn-start-exam').disabled = false;
                    }
                } catch (e) {
                    console.warn("Could not parse saved session", e);
                }
            }
        });

        // Safety on unload
        window.onbeforeunload = function(e) {
            if (examStarted && !isSubmitted) {
                e.preventDefault();
                e.returnValue = '';
            }
        };

        function showToast(msg) {
            const toast = document.getElementById('cbt-toast');
            toast.textContent = msg;
            toast.style.display = 'block';
            setTimeout(() => { toast.style.display = 'none'; }, 2500);
        }

        function toggleStartButton() {
            const agreed = document.getElementById('rules-agree-check').checked;
            document.getElementById('btn-start-exam').disabled = !agreed;
        }

        function startExamSession() {
            candidateName = document.getElementById('cand-name-input').value.trim() || 'Candidate';
            candidateRoll = document.getElementById('cand-roll-input').value.trim() || '$safeRoll';

            // Bind values
            document.getElementById('panel-cand-name').textContent = candidateName;
            document.getElementById('panel-cand-roll').textContent = candidateRoll;
            const letterEl = document.getElementById('cand-avatar-letter');
            if (letterEl) {
                letterEl.textContent = candidateName.charAt(0).toUpperCase();
            }

            document.getElementById('lobby-screen').style.display = 'none';
            document.getElementById('cbt-screen').style.display = 'flex';
            examStarted = true;

            loadQuestion(0);
            startCountdownTimer();
            saveSession();

            // Request fullscreen on desktop/tablets if possible
            if (document.documentElement.requestFullscreen) {
                document.documentElement.requestFullscreen().catch(() => {});
            }
        }

        function formatTimerDisplay(totalSeconds) {
            const h = Math.floor(totalSeconds / 3600);
            const m = Math.floor((totalSeconds % 3600) / 60);
            const s = totalSeconds % 60;
            return [h, m, s].map(v => String(v).padStart(2, '0')).join(':');
        }

        function startCountdownTimer() {
            const displayEl = document.getElementById('timer-display');
            const timerBox = document.getElementById('timer-box');
            displayEl.textContent = formatTimerDisplay(timeRemaining);

            timerInterval = setInterval(() => {
                if (timeRemaining > 0) {
                    timeRemaining--;
                    displayEl.textContent = formatTimerDisplay(timeRemaining);
                    if (timeRemaining <= 300) {
                        timerBox.classList.add('warning');
                    }
                    if (timeRemaining % 10 === 0) {
                        saveSession();
                    }
                } else {
                    clearInterval(timerInterval);
                    alert("Time has elapsed! Your examination will now be submitted.");
                    confirmSubmitExam();
                }
            }, 1000);
        }

        function adjustFontSize(delta) {
            if (delta === 0) currentFontScale = 1.0;
            else if (delta > 0 && currentFontScale < 1.3) currentFontScale += 0.1;
            else if (delta < 0 && currentFontScale > 0.8) currentFontScale -= 0.1;

            const newSize = (15.5 * currentFontScale).toFixed(1) + 'px';
            document.documentElement.style.setProperty('--q-font-size', newSize);
        }

        function setupKeyboardShortcuts() {
            window.addEventListener('keydown', (e) => {
                if (!examStarted || isSubmitted) return;
                // Ignore if active in input field
                if (document.activeElement && document.activeElement.tagName === 'INPUT') return;

                const key = e.key.toUpperCase();
                if (['1', '2', '3', '4', '5', 'A', 'B', 'C', 'D', 'E'].includes(key)) {
                    let optKey = key;
                    if (key === '1') optKey = 'A';
                    if (key === '2') optKey = 'B';
                    if (key === '3') optKey = 'C';
                    if (key === '4') optKey = 'D';
                    if (key === '5') optKey = 'E';
                    selectOption(optKey);
                } else if (e.key === 'ArrowRight' || e.key === 'Enter') {
                    saveAndNext();
                } else if (e.key === 'ArrowLeft') {
                    goToPrevQuestion();
                } else if (e.key === 'Backspace' || e.key === 'Delete') {
                    clearCurrentResponse();
                } else if (key === 'M') {
                    markForReviewAndNext();
                } else if (e.key === 'Escape') {
                    closeSubmitModal();
                    closeQuestionPaperModal();
                    toggleMobilePalette(false);
                }
            });
        }

        function setupTabSwitchMonitor() {
            document.addEventListener('visibilitychange', () => {
                if (examStarted && !isSubmitted && document.visibilityState === 'hidden') {
                    tabSwitchCount++;
                    showToast("Notice: Tab switch detected (" + tabSwitchCount + ")");
                    saveSession();
                }
            });
        }

        function saveSession() {
            if (!examStarted || isSubmitted) return;
            try {
                sessionStorage.setItem(STORAGE_KEY, JSON.stringify({
                    candidateName,
                    candidateRoll,
                    answers,
                    reviewStatus,
                    visitedStatus,
                    timeRemaining,
                    tabSwitchCount,
                    isSubmitted: false
                }));
            } catch (e) {}
        }

        function initPaletteGrid() {
            const grid = document.getElementById('palette-grid');
            grid.innerHTML = '';
            EXAM_DATA.questions.forEach((q, idx) => {
                const btn = document.createElement('button');
                btn.className = 'q-palette-btn st-not-visited';
                btn.id = 'palette-btn-' + idx;
                btn.textContent = q.num || (idx + 1);
                btn.onclick = () => {
                    if (isSavingNext) return;
                    loadQuestion(idx);
                    if (window.innerWidth <= 850) {
                        toggleMobilePalette(false);
                    }
                };
                grid.appendChild(btn);
            });
        }

        function initQuestionPaperModal() {
            const container = document.getElementById('qp-modal-content');
            container.innerHTML = '';
            EXAM_DATA.questions.forEach((q, idx) => {
                const item = document.createElement('div');
                item.className = 'qp-item';

                const hdr = document.createElement('div');
                hdr.className = 'qp-item-hdr';
                hdr.innerHTML = '<span style="font-weight:700; font-size:13px;">Q ' + (q.num || (idx + 1)) + '</span>';

                const jumpBtn = document.createElement('button');
                jumpBtn.className = 'btn-jump-q';
                jumpBtn.textContent = 'Go to Question';
                jumpBtn.onclick = () => {
                    if (isSavingNext) return;
                    closeQuestionPaperModal();
                    loadQuestion(idx);
                };
                hdr.appendChild(jumpBtn);

                const stem = document.createElement('div');
                stem.style.fontSize = '13.5px';
                stem.style.marginBottom = '6px';
                if (q.stemHtml) {
                    stem.innerHTML = q.stemHtml;
                } else {
                    stem.textContent = q.stemRaw || '';
                }

                item.appendChild(hdr);
                item.appendChild(stem);
                container.appendChild(item);
            });
        }

        function openQuestionPaperModal() {
            document.getElementById('qp-modal').style.display = 'flex';
        }
        function closeQuestionPaperModal() {
            document.getElementById('qp-modal').style.display = 'none';
        }

        function parseKeyLetters(raw) {
            if (!raw || typeof raw !== 'string') return [];
            const seen = new Set();
            raw.toUpperCase().split(/[,;\s]+/).forEach(tok => {
                const t = tok.trim();
                if (['A', 'B', 'C', 'D', 'E'].includes(t)) seen.add(t);
            });
            return Array.from(seen).sort();
        }

        function toggleMsqSelection(currentRaw, key) {
            const set = new Set(parseKeyLetters(currentRaw));
            if (set.has(key)) set.delete(key);
            else set.add(key);
            return Array.from(set).sort().join(',');
        }

        function loadQuestion(index) {
            if (index < 0 || index >= EXAM_DATA.questions.length) return;
            currentIndex = index;
            visitedStatus[index] = true;
            pendingAnswer = answers[index] || '';

            const q = EXAM_DATA.questions[index];
            const isMsq = q.isMsq === true;
            const selectedSet = new Set(parseKeyLetters(pendingAnswer));

            document.getElementById('hdr-q-indicator').textContent = 'Q ' + (q.num || (index + 1)) + ' / ' + EXAM_DATA.questions.length;
            document.getElementById('q-title-display').textContent = 'Question ' + (q.num || (index + 1));
            const msqBadge = document.getElementById('q-msq-badge');
            if (msqBadge) {
                msqBadge.style.display = isMsq ? 'inline-flex' : 'none';
            }
            const stemDisplayEl = document.getElementById('q-stem-display');
            if (q.stemHtml) {
                stemDisplayEl.innerHTML = q.stemHtml;
            } else {
                stemDisplayEl.textContent = q.stemRaw || '';
            }

            const formulaBox = document.getElementById('q-formula-box');
            if (q.formula && q.formula.trim().length > 0) {
                formulaBox.style.display = 'block';
                formulaBox.textContent = q.formula;
            } else {
                formulaBox.style.display = 'none';
            }

            const optsContainer = document.getElementById('options-container');
            optsContainer.innerHTML = '';

            q.options.forEach(opt => {
                const isSel = selectedSet.has(opt.key);
                const optItem = document.createElement('div');
                optItem.className = 'option-item' + (isSel ? ' selected' : '');
                optItem.id = 'opt-row-' + opt.key;
                optItem.onclick = () => selectOption(opt.key);

                const bubble = document.createElement('div');
                bubble.className = 'opt-bubble' + (isMsq ? ' msq-box' : '');
                bubble.id = 'opt-bubble-' + opt.key;
                bubble.textContent = (isMsq && isSel) ? '✓' : opt.key;

                const textSpan = document.createElement('div');
                textSpan.className = 'opt-text';
                if (opt.rendered) {
                    textSpan.innerHTML = opt.rendered;
                } else {
                    textSpan.textContent = opt.text || '';
                }

                optItem.appendChild(bubble);
                optItem.appendChild(textSpan);
                optsContainer.appendChild(optItem);
            });

            document.getElementById('btn-prev').disabled = (index === 0);
            const saveNextBtn = document.getElementById('btn-save-next');
            if (index === EXAM_DATA.questions.length - 1) {
                saveNextBtn.innerHTML = 'Save & Submit &rarr;';
            } else {
                saveNextBtn.innerHTML = 'Save & Next &rarr;';
            }

            updatePaletteItem(index);
            updateLegendCounts();
            saveSession();
        }

        function selectOption(key) {
            if (isSavingNext) return;
            const q = EXAM_DATA.questions[currentIndex];
            if (!q) return;
            const isMsq = q.isMsq === true;
            if (isMsq) {
                pendingAnswer = toggleMsqSelection(pendingAnswer, key);
            } else {
                pendingAnswer = key;
            }
            const selectedSet = new Set(parseKeyLetters(pendingAnswer));
            q.options.forEach(opt => {
                const isSel = selectedSet.has(opt.key);
                const row = document.getElementById('opt-row-' + opt.key);
                if (row) {
                    if (isSel) row.classList.add('selected');
                    else row.classList.remove('selected');
                }
                const bubble = document.getElementById('opt-bubble-' + opt.key);
                if (bubble) {
                    bubble.textContent = (isMsq && isSel) ? '✓' : opt.key;
                }
            });
        }

        function clearCurrentResponse() {
            if (isSavingNext) return;
            pendingAnswer = '';
            delete answers[currentIndex];
            delete reviewStatus[currentIndex];
            const q = EXAM_DATA.questions[currentIndex];
            if (q) {
                q.options.forEach(opt => {
                    const row = document.getElementById('opt-row-' + opt.key);
                    if (row) row.classList.remove('selected');
                    const bubble = document.getElementById('opt-bubble-' + opt.key);
                    if (bubble) bubble.textContent = opt.key;
                });
            }
            updatePaletteItem(currentIndex);
            updateLegendCounts();
            saveSession();
        }

        function markForReviewAndNext() {
            if (isSavingNext) return;
            if (pendingAnswer) {
                answers[currentIndex] = pendingAnswer;
            } else {
                delete answers[currentIndex];
            }
            reviewStatus[currentIndex] = true;
            goToNextQuestion();
        }

        function saveAndNext() {
            if (isSavingNext) return;
            const saveNextBtn = document.getElementById('btn-save-next');
            const isLast = (currentIndex === EXAM_DATA.questions.length - 1);
            isSavingNext = true;
            saveNextBtn.disabled = true;
            saveNextBtn.innerHTML = '<span class="btn-spinner"></span>Saving...';

            setTimeout(() => {
                isSavingNext = false;
                saveNextBtn.disabled = false;
                if (isLast) {
                    saveNextBtn.innerHTML = 'Save & Submit &rarr;';
                } else {
                    saveNextBtn.innerHTML = 'Save & Next &rarr;';
                }

                if (pendingAnswer) {
                    answers[currentIndex] = pendingAnswer;
                    delete reviewStatus[currentIndex];
                } else {
                    delete answers[currentIndex];
                }

                if (isLast) {
                    updatePaletteItem(currentIndex);
                    updateLegendCounts();
                    openSubmitModal();
                } else {
                    goToNextQuestion();
                }
            }, 400);
        }

        function goToPrevQuestion() {
            if (isSavingNext) return;
            if (currentIndex > 0) loadQuestion(currentIndex - 1);
        }

        function goToNextQuestion() {
            if (currentIndex < EXAM_DATA.questions.length - 1) {
                loadQuestion(currentIndex + 1);
            } else {
                updatePaletteItem(currentIndex);
                updateLegendCounts();
            }
        }

        function updatePaletteItem(idx) {
            const btn = document.getElementById('palette-btn-' + idx);
            if (!btn) return;
            btn.className = 'q-palette-btn';

            if (idx === currentIndex) btn.classList.add('active-q');

            const isAns = !!answers[idx];
            const isRev = !!reviewStatus[idx];
            const isVis = !!visitedStatus[idx];

            if (isAns && isRev) btn.classList.add('st-ans-review');
            else if (isRev) btn.classList.add('st-review');
            else if (isAns) btn.classList.add('st-answered');
            else if (isVis) btn.classList.add('st-not-answered');
            else btn.classList.add('st-not-visited');
        }

        function updateLegendCounts() {
            let answered = 0, notAnswered = 0, notVisited = 0, markedReview = 0, ansReview = 0;
            EXAM_DATA.questions.forEach((_, idx) => {
                const isAns = !!answers[idx];
                const isRev = !!reviewStatus[idx];
                const isVis = !!visitedStatus[idx];

                if (isRev && isAns) ansReview++;
                else if (isRev) markedReview++;
                else if (isAns) answered++;
                else if (isVis) notAnswered++;
                else notVisited++;
                updatePaletteItem(idx);
            });

            document.getElementById('leg-ans-cnt').textContent = answered;
            document.getElementById('leg-unans-cnt').textContent = notAnswered;
            document.getElementById('leg-visit-cnt').textContent = notVisited;
            document.getElementById('leg-rev-cnt').textContent = markedReview;
            const ansRevEl = document.getElementById('leg-ans-rev-cnt');
            if (ansRevEl) ansRevEl.textContent = ansReview;
        }

        function toggleMobilePalette(forceState) {
            const panel = document.getElementById('cbt-side-panel');
            if (typeof forceState === 'boolean') {
                if (forceState) panel.classList.add('open');
                else panel.classList.remove('open');
            } else {
                panel.classList.toggle('open');
            }
        }

        function openSubmitModal() {
            let answered = 0, notAnswered = 0, notVisited = 0, markedReview = 0, ansReview = 0;
            EXAM_DATA.questions.forEach((_, idx) => {
                const isAns = !!answers[idx];
                const isRev = !!reviewStatus[idx];
                const isVis = !!visitedStatus[idx];

                if (isRev && isAns) ansReview++;
                else if (isRev) markedReview++;
                else if (isAns) answered++;
                else if (isVis) notAnswered++;
                else notVisited++;
            });

            document.getElementById('mod-tot').textContent = EXAM_DATA.questions.length;
            document.getElementById('mod-ans').textContent = answered;
            document.getElementById('mod-unans').textContent = notAnswered;
            document.getElementById('mod-rev').textContent = markedReview;
            const modAnsRev = document.getElementById('mod-ans-rev');
            if (modAnsRev) modAnsRev.textContent = ansReview;
            document.getElementById('mod-notvis').textContent = notVisited;

            const warnEl = document.getElementById('unanswered-warning');
            if (notAnswered > 0 || notVisited > 0) {
                warnEl.style.display = 'block';
                warnEl.textContent = '⚠️ You have ' + (notAnswered + notVisited) + ' unanswered question(s).';
            } else {
                warnEl.style.display = 'none';
            }

            document.getElementById('submit-modal').style.display = 'flex';
        }

        function closeSubmitModal() {
            document.getElementById('submit-modal').style.display = 'none';
        }

        function confirmSubmitExam() {
            closeSubmitModal();
            clearInterval(timerInterval);
            isSubmitted = true;

            try {
                sessionStorage.removeItem(STORAGE_KEY);
            } catch (e) {}

            document.getElementById('cbt-screen').style.display = 'none';
            document.getElementById('cbt-header').style.display = 'none';
            document.getElementById('results-screen').style.display = 'block';

            renderPerformanceReport();
        }

        function renderPerformanceReport() {
            document.getElementById('res-date').textContent = new Date().toLocaleString();
            document.getElementById('res-cand-name').textContent = candidateName;
            document.getElementById('res-cand-roll').textContent = candidateRoll;

            let correctCount = 0, partialCount = 0, wrongCount = 0, unattemptedCount = 0;
            let rawScore = 0.0;
            const posMarks = EXAM_DATA.meta.positiveMarks || 4.0;
            const negMarks = (typeof EXAM_DATA.meta.negativeMarks === 'number') ? EXAM_DATA.meta.negativeMarks : 1.0;
            const unkMarks = (typeof EXAM_DATA.meta.unattendedMarks === 'number') ? EXAM_DATA.meta.unattendedMarks : 0.0;
            const msqPolicy = EXAM_DATA.meta.msqScoringPolicy || 'ALL_OR_NOTHING';

            const solContainer = document.getElementById('solutions-container');
            solContainer.innerHTML = '';

            EXAM_DATA.questions.forEach((q, idx) => {
                const isMsq = q.isMsq === true;
                const userLetters = parseKeyLetters(answers[idx]);
                const officialLetters = parseKeyLetters(q.correctAnswer);
                const userSet = new Set(userLetters);
                const officialSet = new Set(officialLetters);

                const isAttempted = userLetters.length > 0;
                const chosenCorrect = userLetters.filter(l => officialSet.has(l)).length;
                const chosenWrong = userLetters.filter(l => !officialSet.has(l)).length;

                let status = 'INCORRECT';
                let qMarks = -negMarks;
                if (!isAttempted) {
                    status = 'UNATTEMPTED';
                    qMarks = -unkMarks;
                    unattemptedCount++;
                } else if (officialLetters.length > 0 && chosenWrong === 0 && chosenCorrect === officialLetters.length) {
                    status = 'CORRECT';
                    qMarks = posMarks;
                    correctCount++;
                } else if (msqPolicy === 'PARTIAL_STRICT' && officialLetters.length >= 2 && chosenWrong === 0 && chosenCorrect > 0 && chosenCorrect < officialLetters.length) {
                    status = 'PARTIAL';
                    qMarks = Math.round((posMarks * (chosenCorrect / officialLetters.length)) * 100) / 100;
                    partialCount++;
                } else {
                    status = 'INCORRECT';
                    qMarks = -negMarks;
                    wrongCount++;
                }
                rawScore += qMarks;

                const card = document.createElement('div');
                card.className = 'sol-card';
                card.dataset.status = status;

                const hdr = document.createElement('div');
                hdr.className = 'sol-header';

                const qNumEl = document.createElement('div');
                qNumEl.className = 'sol-qnum';
                qNumEl.innerHTML = 'Question ' + (q.num || (idx + 1)) + (isMsq ? ' <span class="msq-badge" style="display:inline-flex;">MSQ</span>' : '');

                const tag = document.createElement('div');
                if (status === 'CORRECT') {
                    tag.className = 'sol-tag tag-correct';
                    tag.textContent = 'CORRECT (+' + posMarks.toFixed(2) + ')';
                } else if (status === 'PARTIAL') {
                    tag.className = 'sol-tag tag-partial';
                    tag.textContent = 'PARTIAL (+' + qMarks.toFixed(2) + ')';
                } else if (status === 'UNATTEMPTED') {
                    tag.className = 'sol-tag tag-unattempted';
                    tag.textContent = unkMarks > 0 ? 'UNATTEMPTED (-' + unkMarks.toFixed(2) + ')' : 'UNATTEMPTED (0.00)';
                } else {
                    tag.className = 'sol-tag tag-incorrect';
                    tag.textContent = 'INCORRECT (-' + negMarks.toFixed(2) + ')';
                }

                hdr.appendChild(qNumEl);
                hdr.appendChild(tag);
                card.appendChild(hdr);

                const stem = document.createElement('div');
                stem.className = 'sol-qtext';
                if (q.stemHtml) {
                    stem.innerHTML = q.stemHtml;
                } else {
                    stem.textContent = q.stemRaw || '';
                }
                card.appendChild(stem);

                const optsBox = document.createElement('div');
                optsBox.className = 'sol-options-box';

                q.options.forEach(opt => {
                    const row = document.createElement('div');
                    const isThisCorrect = officialSet.has(opt.key);
                    const isThisSelected = userSet.has(opt.key);

                    if (isThisSelected && isThisCorrect) row.className = 'sol-opt-row is-correct';
                    else if (!isThisSelected && isThisCorrect && (isMsq || isAttempted)) row.className = isMsq ? 'sol-opt-row is-missed-correct' : 'sol-opt-row is-correct';
                    else if (isThisSelected && !isThisCorrect) row.className = 'sol-opt-row is-wrong-selection';
                    else row.className = 'sol-opt-row';

                    const badge = document.createElement('div');
                    badge.className = 'sol-opt-badge' + (isMsq ? ' msq-box' : '');
                    badge.textContent = opt.key;

                    const txt = document.createElement('div');
                    txt.style.flex = '1';
                    if (opt.rendered) {
                        txt.innerHTML = opt.rendered;
                    } else {
                        txt.textContent = opt.text || '';
                    }

                    row.appendChild(badge);
                    row.appendChild(txt);

                    if (isThisSelected && isThisCorrect) {
                        const note = document.createElement('span');
                        note.style.fontSize = '11px';
                        note.style.color = 'var(--success)';
                        note.textContent = '✓ Chosen (Correct)';
                        row.appendChild(note);
                    } else if (isThisSelected) {
                        const note = document.createElement('span');
                        note.style.fontSize = '11px';
                        note.style.color = 'var(--danger)';
                        note.textContent = '✗ Your Choice';
                        row.appendChild(note);
                    } else if (isThisCorrect) {
                        const note = document.createElement('span');
                        note.style.fontSize = '11px';
                        note.style.color = isMsq ? '#0d9488' : 'var(--success)';
                        note.textContent = isMsq ? '★ Missed Correct' : '✓ Correct Answer';
                        row.appendChild(note);
                    }

                    optsBox.appendChild(row);
                });
                card.appendChild(optsBox);

                if (q.explanationHtml && q.explanationHtml.trim().length > 0) {
                    const expBox = document.createElement('div');
                    expBox.className = 'sol-exp-box';

                    const expTitle = document.createElement('div');
                    expTitle.className = 'sol-exp-title';
                    expTitle.innerHTML = '&#9733; Detailed Step-by-Step Explanation';

                    const expBody = document.createElement('div');
                    expBody.innerHTML = q.explanationHtml;

                    expBox.appendChild(expTitle);
                    expBox.appendChild(expBody);
                    card.appendChild(expBox);
                }

                solContainer.appendChild(card);
            });

            const maxMarks = EXAM_DATA.questions.length * posMarks;
            const attemptedTotal = correctCount + partialCount + wrongCount;
            const accuracy = attemptedTotal > 0 ? Math.round((correctCount / attemptedTotal) * 100) : 0;

            document.getElementById('res-score').textContent = (Math.round(rawScore * 100) / 100).toFixed(2);
            document.getElementById('res-max-score').textContent = '/ ' + maxMarks.toFixed(1);
            document.getElementById('res-total-q').textContent = EXAM_DATA.questions.length;
            document.getElementById('res-correct-cnt').textContent = correctCount;
            const corLbl = document.getElementById('res-correct-lbl');
            if (corLbl) corLbl.textContent = 'Correct (+' + posMarks.toFixed(2) + ')';

            const parCard = document.getElementById('res-partial-card');
            const parBtn = document.getElementById('flt-par-btn');
            if (partialCount > 0 || msqPolicy === 'PARTIAL_STRICT') {
                if (parCard) parCard.style.display = 'flex';
                if (parBtn) parBtn.style.display = 'inline-block';
            }
            const parCntEl = document.getElementById('res-partial-cnt');
            if (parCntEl) parCntEl.textContent = partialCount;
            const fltParEl = document.getElementById('flt-par');
            if (fltParEl) fltParEl.textContent = partialCount;

            document.getElementById('res-wrong-cnt').textContent = wrongCount;
            const wrgLbl = document.getElementById('res-wrong-lbl');
            if (wrgLbl) wrgLbl.textContent = 'Incorrect (-' + negMarks.toFixed(2) + ')';
            document.getElementById('res-unattempt-cnt').textContent = unattemptedCount;
            document.getElementById('res-accuracy').textContent = accuracy + '%';
            document.getElementById('res-tab-switches').textContent = tabSwitchCount;

            document.getElementById('flt-all').textContent = EXAM_DATA.questions.length;
            document.getElementById('flt-cor').textContent = correctCount;
            document.getElementById('flt-inc').textContent = wrongCount;
            document.getElementById('flt-una').textContent = unattemptedCount;
        }

        function filterSolutions(type, btnElement) {
            activeFilter = type;
            document.querySelectorAll('.filter-btn').forEach(b => b.classList.remove('active'));
            if (btnElement) btnElement.classList.add('active');

            const cards = document.querySelectorAll('.sol-card');
            cards.forEach(c => {
                if (type === 'ALL' || c.dataset.status === type) {
                    c.style.display = 'block';
                } else {
                    c.style.display = 'none';
                }
            });
        }

        function shareScorecard() {
            const score = document.getElementById('res-score').textContent;
            const maxScore = document.getElementById('res-max-score').textContent;
            const accuracy = document.getElementById('res-accuracy').textContent;
            const textSummary =
                "CBT Test Result:\n" +
                "Candidate: " + candidateName + " (Roll: " + candidateRoll + ")\n" +
                "Exam: " + (EXAM_DATA.meta.title || "Exam") + "\n" +
                "Subject: " + (EXAM_DATA.meta.subject || "Subject") + "\n" +
                "Score: " + score + " " + maxScore + " (Accuracy: " + accuracy + ")\n" +
                "Tab Switches: " + tabSwitchCount + "\n" +
                "Date: " + new Date().toLocaleDateString();

            if (navigator.share) {
                navigator.share({
                    title: 'Exam Scorecard - ' + candidateName,
                    text: textSummary
                }).catch(() => {
                    copyToClipboard(textSummary);
                });
            } else {
                copyToClipboard(textSummary);
            }
        }

        function copyToClipboard(text) {
            navigator.clipboard.writeText(text).then(() => {
                showToast("Scorecard copied to clipboard!");
            }).catch(() => {
                showToast("Scorecard summary generated.");
            });
        }

        function exportResultDataJson() {
            const resultPayload = {
                candidateName,
                candidateRoll,
                examTitle: EXAM_DATA.meta.title,
                subject: EXAM_DATA.meta.subject,
                seriesCode: EXAM_DATA.meta.seriesCode,
                timestamp: new Date().toISOString(),
                totalQuestions: EXAM_DATA.questions.length,
                answers,
                tabSwitchCount,
                score: document.getElementById('res-score').textContent,
                maxScore: document.getElementById('res-max-score').textContent,
                accuracy: document.getElementById('res-accuracy').textContent
            };

            const dataStr = "data:text/json;charset=utf-8," + encodeURIComponent(JSON.stringify(resultPayload, null, 2));
            const dlAnchor = document.createElement('a');
            dlAnchor.setAttribute("href", dataStr);
            dlAnchor.setAttribute("download", "Roll_" + candidateRoll + "_Scorecard.json");
            document.body.appendChild(dlAnchor);
            dlAnchor.click();
            dlAnchor.remove();
        }

        function retakeExam() {
            if (confirm("Do you want to clear your current answers and retake this test?")) {
                try { sessionStorage.removeItem(STORAGE_KEY); } catch (e) {}
                location.reload();
            }
        }
""".trimEnd()
