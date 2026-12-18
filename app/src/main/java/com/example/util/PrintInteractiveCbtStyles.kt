package com.example.util

internal fun interactiveCbtCss(): String = """
        :root {
            --bg-page: #f8fafc;
            --bg-card: #ffffff;
            --border-color: #e2e8f0;
            --text-main: #0f172a;
            --text-muted: #64748b;
            --primary: #2563eb;
            --primary-hover: #1d4ed8;
            --primary-light: #eff6ff;
            --teal: #0d9488;
            --teal-light: #f0fdfa;
            --success: #16a34a;
            --success-light: #dcfce7;
            --danger: #dc2626;
            --danger-light: #fee2e2;
            --warning: #ea580c;
            --warning-light: #ffedd5;
            --purple: #7c3aed;
            --purple-light: #f3e8ff;
            --gray-palette: #94a3b8;
            --gray-unvisited: #e2e8f0;
            --q-font-size: 15.5px;
            --header-h: 44px;
        }

        * {
            box-sizing: border-box;
            margin: 0;
            padding: 0;
            -webkit-tap-highlight-color: transparent;
        }

        body {
            font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, "Helvetica Neue", Arial, sans-serif;
            background-color: var(--bg-page);
            color: var(--text-main);
            min-height: 100vh;
            min-height: -webkit-fill-available;
            display: flex;
            flex-direction: column;
            overflow-x: hidden;
        }

        /* Lobby & Candidate Verification Screen */
        #lobby-screen {
            position: fixed;
            inset: 0;
            background: linear-gradient(135deg, #0f172a 0%, #1e293b 100%);
            display: flex;
            align-items: center;
            justify-content: center;
            z-index: 1000;
            padding: 16px;
            overflow-y: auto;
        }

        .lobby-card {
            background: #ffffff;
            border-radius: 14px;
            max-width: 560px;
            width: 100%;
            padding: 24px;
            box-shadow: 0 12px 30px rgba(0,0,0,0.3);
            margin: auto;
        }

        .lobby-header {
            text-align: center;
            border-bottom: 1.5px solid var(--border-color);
            padding-bottom: 14px;
            margin-bottom: 16px;
        }

        .lobby-inst {
            font-size: 11px;
            font-weight: 800;
            letter-spacing: 1px;
            color: var(--teal);
            text-transform: uppercase;
        }

        .lobby-title {
            font-size: 18px;
            font-weight: 800;
            color: var(--text-main);
            margin-top: 3px;
        }

        .lobby-subject {
            font-size: 12.5px;
            color: var(--text-muted);
            margin-top: 2px;
        }

        .lobby-inputs {
            display: flex;
            flex-direction: column;
            gap: 12px;
            margin-bottom: 16px;
        }

        .input-group label {
            display: block;
            font-size: 11.5px;
            font-weight: 700;
            color: var(--text-muted);
            margin-bottom: 4px;
            text-transform: uppercase;
            letter-spacing: 0.5px;
        }

        .lobby-input {
            width: 100%;
            padding: 10px 12px;
            font-size: 14.5px;
            font-weight: 600;
            border: 1.5px solid var(--border-color);
            border-radius: 7px;
            background: #f8fafc;
            color: var(--text-main);
            outline: none;
            transition: border-color 0.15s ease;
        }
        .lobby-input:focus {
            border-color: var(--primary);
            background: #ffffff;
        }

        .lobby-meta-grid {
            display: grid;
            grid-template-columns: repeat(4, 1fr);
            gap: 8px;
            background: #f8fafc;
            padding: 10px;
            border-radius: 8px;
            border: 1px solid var(--border-color);
            margin-bottom: 14px;
            text-align: center;
        }

        .meta-stat-item .val {
            font-size: 14px;
            font-weight: 800;
            color: var(--text-main);
        }
        .meta-stat-item .lbl {
            font-size: 10px;
            color: var(--text-muted);
            text-transform: uppercase;
            font-weight: 700;
        }

        .lobby-rules-box {
            background: #f1f5f9;
            border-radius: 8px;
            padding: 12px;
            font-size: 12px;
            line-height: 1.5;
            color: var(--text-main);
            max-height: 130px;
            overflow-y: auto;
            margin-bottom: 14px;
        }
        .lobby-rules-box ul {
            padding-left: 18px;
        }
        .lobby-rules-box li {
            margin-bottom: 4px;
        }

        .lobby-agree-row {
            display: flex;
            align-items: center;
            gap: 8px;
            font-size: 12.5px;
            color: var(--text-main);
            cursor: pointer;
            user-select: none;
            margin-bottom: 16px;
        }
        .lobby-agree-row input {
            width: 17px;
            height: 17px;
            cursor: pointer;
        }

        .btn-start-exam {
            width: 100%;
            padding: 12px;
            border-radius: 8px;
            border: none;
            background: var(--success);
            color: #ffffff;
            font-size: 15px;
            font-weight: 800;
            cursor: pointer;
            letter-spacing: 0.5px;
            transition: background 0.15s ease;
        }
        .btn-start-exam:hover:not(:disabled) {
            background: #15803d;
        }
        .btn-start-exam:disabled {
            opacity: 0.45;
            cursor: not-allowed;
            background: var(--gray-palette);
        }

        /* Slimline 42px Adaptive Header */
        .cbt-header {
            background: #0f172a;
            color: #ffffff;
            height: var(--header-h);
            padding: 0 12px;
            display: flex;
            align-items: center;
            justify-content: space-between;
            position: sticky;
            top: 0;
            z-index: 100;
            box-shadow: 0 1px 4px rgba(0,0,0,0.15);
            flex-shrink: 0;
        }

        .header-left {
            display: flex;
            align-items: center;
            gap: 8px;
            min-width: 0;
        }

        .header-sub-badge {
            font-size: 11.5px;
            font-weight: 700;
            color: #f8fafc;
            white-space: nowrap;
            overflow: hidden;
            text-overflow: ellipsis;
            max-width: 160px;
        }

        .header-q-progress {
            font-size: 11.5px;
            padding: 2px 7px;
            background: rgba(255,255,255,0.12);
            border-radius: 4px;
            color: #38bdf8;
            font-weight: 700;
            white-space: nowrap;
        }

        .header-right {
            display: flex;
            align-items: center;
            gap: 8px;
            flex-shrink: 0;
        }

        .timer-box {
            display: flex;
            align-items: center;
            gap: 5px;
            background: rgba(13, 148, 136, 0.25);
            border: 1px solid var(--teal);
            padding: 3px 8px;
            border-radius: 6px;
            color: #5eead4;
            font-family: monospace;
            font-size: 13.5px;
            font-weight: 800;
            letter-spacing: 0.5px;
        }
        .timer-box.warning {
            background: rgba(220, 38, 38, 0.25);
            border-color: var(--danger);
            color: #fca5a5;
            animation: pulse-warn 1s infinite alternate;
        }

        .font-scale-group {
            display: flex;
            gap: 2px;
            background: rgba(255,255,255,0.1);
            padding: 2px;
            border-radius: 4px;
        }
        .btn-font-scale {
            background: transparent;
            border: none;
            color: #cbd5e1;
            padding: 2px 5px;
            font-size: 11px;
            font-weight: 700;
            cursor: pointer;
            border-radius: 3px;
        }
        .btn-font-scale:hover {
            background: rgba(255,255,255,0.2);
            color: #ffffff;
        }

        .btn-hdr-action {
            background: rgba(255,255,255,0.12);
            border: 1px solid rgba(255,255,255,0.2);
            color: #ffffff;
            padding: 4px 8px;
            border-radius: 5px;
            font-size: 11px;
            font-weight: 700;
            cursor: pointer;
            display: flex;
            align-items: center;
            gap: 4px;
            white-space: nowrap;
        }
        .btn-hdr-action:hover {
            background: rgba(255,255,255,0.22);
        }

        .btn-toggle-palette {
            display: none;
        }

        /* Main CBT Viewport Layout */
        .cbt-container {
            display: none;
            flex: 1;
            max-width: 1400px;
            margin: 0 auto;
            width: 100%;
            height: calc(100vh - var(--header-h));
            overflow: hidden;
            position: relative;
        }

        .cbt-main-panel {
            flex: 1;
            display: flex;
            flex-direction: column;
            height: 100%;
            min-width: 0;
            background: var(--bg-page);
        }

        /* Independent Scrollable Question Area */
        .q-scroll-area {
            flex: 1;
            overflow-y: auto;
            -webkit-overflow-scrolling: touch;
            padding: 14px 18px;
        }

        .q-meta-bar {
            display: flex;
            align-items: center;
            justify-content: space-between;
            padding-bottom: 8px;
            border-bottom: 1.5px solid var(--border-color);
            margin-bottom: 12px;
        }

        .q-num-tag {
            font-size: 15px;
            font-weight: 800;
            color: var(--text-main);
        }

        .q-marking-tag {
            display: flex;
            gap: 6px;
            font-size: 11.5px;
            font-weight: 700;
        }

        .mark-pos {
            color: var(--success);
            background: var(--success-light);
            padding: 1px 7px;
            border-radius: 4px;
        }
        .mark-neg {
            color: var(--danger);
            background: var(--danger-light);
            padding: 1px 7px;
            border-radius: 4px;
        }

        /* Question Stem Card */
        .q-card {
            background: var(--bg-card);
            border: 1.5px solid var(--border-color);
            border-radius: 9px;
            padding: 16px;
            margin-bottom: 14px;
            box-shadow: 0 1px 3px rgba(0,0,0,0.03);
        }

        .q-text {
            font-size: var(--q-font-size);
            line-height: 1.6;
            color: var(--text-main);
            word-break: break-word;
        }

        .q-formula-box {
            margin-top: 8px;
            padding: 8px 12px;
            background: #f1f5f9;
            border-left: 3px solid var(--primary);
            font-family: monospace;
            font-size: 13.5px;
            border-radius: 0 6px 6px 0;
        }

        /* Options List */
        .options-list {
            display: flex;
            flex-direction: column;
            gap: 9px;
            margin-bottom: 14px;
        }

        .option-item {
            display: flex;
            align-items: center;
            gap: 12px;
            min-height: 48px;
            padding: 10px 14px;
            background: var(--bg-card);
            border: 1.5px solid var(--border-color);
            border-radius: 8px;
            cursor: pointer;
            transition: all 0.12s ease;
            user-select: none;
        }
        .option-item:hover {
            border-color: var(--primary);
            background: var(--primary-light);
        }
        .option-item.selected {
            border-color: var(--primary);
            background: var(--primary-light);
            box-shadow: 0 0 0 1px var(--primary);
        }

        .opt-bubble {
            width: 30px;
            height: 30px;
            border-radius: 50%;
            border: 2px solid var(--border-color);
            display: flex;
            align-items: center;
            justify-content: center;
            font-size: 12.5px;
            font-weight: 800;
            color: var(--text-muted);
            background: #ffffff;
            flex-shrink: 0;
            transition: all 0.12s ease;
        }
        .opt-bubble.msq-box {
            border-radius: 6px;
        }
        .option-item.selected .opt-bubble {
            border-color: var(--primary);
            background: var(--primary);
            color: #ffffff;
        }
        .msq-badge {
            display: none;
            align-items: center;
            gap: 4px;
            background: #eef2ff;
            color: #4338ca;
            border: 1px solid #c7d2fe;
            border-radius: 5px;
            padding: 2px 8px;
            font-size: 11px;
            font-weight: 800;
            letter-spacing: 0.2px;
        }

        .opt-text {
            font-size: var(--q-font-size);
            line-height: 1.45;
            color: var(--text-main);
            flex: 1;
        }

        /* Sticky Bottom Toolbar */
        .q-actions-bar {
            background: #ffffff;
            border-top: 1.5px solid var(--border-color);
            padding: 10px 16px;
            display: flex;
            align-items: center;
            justify-content: space-between;
            gap: 8px;
            flex-shrink: 0;
            box-shadow: 0 -2px 8px rgba(0,0,0,0.04);
            flex-wrap: wrap;
        }

        .btn-cbt {
            padding: 8px 14px;
            border-radius: 6px;
            font-size: 12.5px;
            font-weight: 700;
            cursor: pointer;
            border: none;
            display: inline-flex;
            align-items: center;
            justify-content: center;
            gap: 5px;
            transition: all 0.12s ease;
            white-space: nowrap;
        }
        .btn-cbt:disabled {
            opacity: 0.45;
            cursor: not-allowed;
        }

        .btn-prev {
            background: #ffffff;
            color: var(--text-main);
            border: 1.5px solid var(--border-color);
        }
        .btn-prev:hover:not(:disabled) { background: #f1f5f9; }

        .btn-clear {
            background: #ffffff;
            color: var(--warning);
            border: 1.5px solid var(--warning);
        }
        .btn-clear:hover:not(:disabled) { background: var(--warning-light); }

        .btn-review {
            background: #ffffff;
            color: var(--purple);
            border: 1.5px solid var(--purple);
        }
        .btn-review:hover:not(:disabled) { background: var(--purple-light); }

        .btn-save-next {
            background: var(--primary);
            color: #ffffff;
        }
        .btn-save-next:hover:not(:disabled) { background: var(--primary-hover); }

        /* Side Palette Panel */
        .cbt-side-panel {
            width: 300px;
            background: var(--bg-card);
            border-left: 1.5px solid var(--border-color);
            display: flex;
            flex-direction: column;
            height: 100%;
            overflow-y: auto;
            flex-shrink: 0;
        }

        .candidate-card {
            padding: 10px 14px;
            background: #f1f5f9;
            border-bottom: 1.5px solid var(--border-color);
            display: flex;
            align-items: center;
            gap: 12px;
        }
        .cand-avatar-box {
            width: 44px;
            height: 48px;
            border-radius: 4px;
            border: 1.5px solid #94a3b8;
            background: #ffffff;
            display: flex;
            flex-direction: column;
            align-items: center;
            justify-content: center;
            flex-shrink: 0;
            box-shadow: inset 0 0 4px rgba(0,0,0,0.06);
        }
        .cand-info h4 {
            font-size: 13.5px;
            font-weight: 800;
            color: var(--text-main);
            margin: 0;
            white-space: nowrap;
            overflow: hidden;
            text-overflow: ellipsis;
            max-width: 190px;
        }
        .cand-info p {
            font-size: 11px;
            color: var(--text-muted);
            margin-top: 2px;
        }

        .palette-legend {
            padding: 10px 12px;
            display: grid;
            grid-template-columns: 1fr 1fr;
            gap: 8px;
            border-bottom: 1.5px solid var(--border-color);
            font-size: 11px;
            background: #f8fafc;
        }
        .legend-item {
            display: flex;
            align-items: center;
            gap: 7px;
            color: var(--text-main);
            font-size: 10.5px;
            font-weight: 600;
        }
        .legend-pill {
            width: 24px;
            height: 24px;
            display: flex;
            align-items: center;
            justify-content: center;
            font-size: 10.5px;
            font-weight: 800;
            flex-shrink: 0;
        }
        .pill-answered {
            background: #22c55e;
            color: #ffffff;
            clip-path: polygon(0% 0%, 100% 0%, 100% 75%, 50% 100%, 0% 75%);
        }
        .pill-not-answered {
            background: #ef4444;
            color: #ffffff;
            clip-path: polygon(0% 20%, 50% 0%, 100% 20%, 100% 100%, 0% 100%);
        }
        .pill-not-visited {
            background: #e2e8f0;
            color: #1e293b;
            border-radius: 4px;
            border: 1px solid #cbd5e1;
        }
        .pill-review {
            background: #7c3aed;
            color: #ffffff;
            border-radius: 50%;
        }
        .pill-ans-review {
            background: #7c3aed;
            color: #ffffff;
            border-radius: 50%;
            position: relative;
        }
        .pill-ans-review::after {
            content: "";
            position: absolute;
            bottom: 1px;
            right: 1px;
            width: 7px;
            height: 7px;
            background: #22c55e;
            border-radius: 50%;
            border: 1.5px solid #ffffff;
        }

        .palette-box {
            padding: 12px;
            flex: 1;
            overflow-y: auto;
        }
        .palette-title {
            font-size: 11.5px;
            font-weight: 800;
            color: #1e293b;
            margin-bottom: 8px;
            text-transform: uppercase;
            letter-spacing: 0.5px;
        }

        .palette-grid {
            display: grid;
            grid-template-columns: repeat(5, 1fr);
            gap: 7px;
        }

        .q-palette-btn {
            height: 38px;
            border: none;
            font-size: 13px;
            font-weight: 800;
            cursor: pointer;
            display: flex;
            align-items: center;
            justify-content: center;
            transition: transform 0.1s ease;
            position: relative;
        }
        .q-palette-btn:hover {
            transform: scale(1.08);
        }
        .q-palette-btn.active-q {
            box-shadow: 0 0 0 2.5px #0f172a !important;
            font-weight: 900;
            transform: scale(1.05);
        }
        .q-palette-btn.st-not-visited {
            background: #e2e8f0;
            color: #1e293b;
            border-radius: 4px;
            border: 1px solid #cbd5e1;
        }
        .q-palette-btn.st-not-answered {
            background: #ef4444;
            color: #ffffff;
            clip-path: polygon(0% 20%, 50% 0%, 100% 20%, 100% 100%, 0% 100%);
        }
        .q-palette-btn.st-answered {
            background: #22c55e;
            color: #ffffff;
            clip-path: polygon(0% 0%, 100% 0%, 100% 75%, 50% 100%, 0% 75%);
        }
        .q-palette-btn.st-review {
            background: #7c3aed;
            color: #ffffff;
            border-radius: 50%;
        }
        .q-palette-btn.st-ans-review {
            background: #7c3aed;
            color: #ffffff;
            border-radius: 50%;
            position: relative;
        }
        .q-palette-btn.st-ans-review::after {
            content: "";
            position: absolute;
            bottom: 2px;
            right: 2px;
            width: 8px;
            height: 8px;
            background: #22c55e;
            border-radius: 50%;
            border: 1.5px solid #ffffff;
        }

        .palette-footer {
            padding: 12px;
            border-top: 1px solid var(--border-color);
            background: #f8fafc;
        }
        .btn-submit-exam {
            width: 100%;
            background: #0f172a;
            color: #ffffff;
            padding: 11px;
            font-size: 13.5px;
            font-weight: 800;
            letter-spacing: 0.5px;
            text-transform: uppercase;
        }
        .btn-submit-exam:hover { background: #1e293b; }

        /* Modals */
        .modal-overlay {
            position: fixed;
            inset: 0;
            background: rgba(0,0,0,0.6);
            display: none;
            align-items: center;
            justify-content: center;
            z-index: 500;
            padding: 14px;
        }
        .modal-card {
            background: #ffffff;
            border-radius: 12px;
            max-width: 500px;
            width: 100%;
            padding: 22px;
            box-shadow: 0 10px 25px rgba(0,0,0,0.25);
            max-height: 90vh;
            overflow-y: auto;
        }
        .modal-title {
            font-size: 17px;
            font-weight: 800;
            margin-bottom: 8px;
            color: var(--text-main);
        }
        .modal-summary-table {
            width: 100%;
            border-collapse: collapse;
            margin: 14px 0;
            font-size: 13px;
        }
        .modal-summary-table td, .modal-summary-table th {
            padding: 7px 10px;
            border: 1px solid var(--border-color);
        }
        .modal-summary-table th {
            background: #f8fafc;
            text-align: left;
            font-weight: 700;
        }
        .modal-actions {
            display: flex;
            gap: 8px;
            justify-content: flex-end;
            margin-top: 16px;
        }

        /* Question Paper Modal */
        #qp-modal .modal-card {
            max-width: 750px;
        }
        .qp-item {
            padding: 12px;
            border-bottom: 1px solid var(--border-color);
        }
        .qp-item-hdr {
            display: flex;
            align-items: center;
            justify-content: space-between;
            margin-bottom: 6px;
        }
        .btn-jump-q {
            padding: 3px 8px;
            font-size: 11px;
            font-weight: 700;
            background: var(--primary);
            color: #ffffff;
            border: none;
            border-radius: 4px;
            cursor: pointer;
        }

        /* Results / Scorecard View */
        #results-screen {
            display: none;
            max-width: 1050px;
            margin: 0 auto;
            width: 100%;
            padding: 20px 14px;
        }

        .score-hero-card {
            background: linear-gradient(135deg, #0f172a 0%, #1e293b 100%);
            border-radius: 12px;
            padding: 24px;
            color: #ffffff;
            display: flex;
            justify-content: space-between;
            align-items: center;
            margin-bottom: 20px;
            box-shadow: 0 4px 14px rgba(0,0,0,0.12);
            flex-wrap: wrap;
            gap: 16px;
        }
        .score-hero-left h2 {
            font-size: 22px;
            font-weight: 800;
            margin-bottom: 4px;
        }
        .score-hero-left p {
            font-size: 13px;
            color: #cbd5e1;
        }
        .score-badge-box {
            display: flex;
            align-items: baseline;
            gap: 6px;
            background: rgba(255,255,255,0.12);
            padding: 10px 18px;
            border-radius: 10px;
            border: 1px solid rgba(255,255,255,0.2);
        }
        .score-number {
            font-size: 34px;
            font-weight: 900;
            color: #38bdf8;
        }
        .score-total {
            font-size: 16px;
            color: #94a3b8;
            font-weight: 700;
        }

        .stats-grid {
            display: grid;
            grid-template-columns: repeat(auto-fit, minmax(140px, 1fr));
            gap: 12px;
            margin-bottom: 20px;
        }
        .stat-card {
            background: var(--bg-card);
            border: 1.5px solid var(--border-color);
            border-radius: 8px;
            padding: 14px;
            display: flex;
            flex-direction: column;
            gap: 3px;
        }
        .stat-card .st-val {
            font-size: 22px;
            font-weight: 900;
        }
        .stat-card .st-label {
            font-size: 11px;
            font-weight: 700;
            text-transform: uppercase;
            color: var(--text-muted);
        }
        .stat-card.correct { border-color: var(--success); background: #f0fdf4; color: var(--success); }
        .stat-card.partial { border-color: #d97706; background: #fffbeb; color: #b45309; }
        .stat-card.incorrect { border-color: var(--danger); background: #fef2f2; color: var(--danger); }
        .stat-card.accuracy { border-color: var(--teal); background: var(--teal-light); color: var(--teal); }

        .results-actions-bar {
            display: flex;
            align-items: center;
            justify-content: space-between;
            margin-bottom: 18px;
            flex-wrap: wrap;
            gap: 10px;
        }
        .filter-tabs {
            display: flex;
            gap: 5px;
            flex-wrap: wrap;
        }
        .filter-btn {
            padding: 5px 12px;
            border-radius: 18px;
            font-size: 12px;
            font-weight: 700;
            border: 1.5px solid var(--border-color);
            background: #ffffff;
            cursor: pointer;
        }
        .filter-btn.active {
            background: #0f172a;
            color: #ffffff;
            border-color: #0f172a;
        }

        .results-action-buttons {
            display: flex;
            gap: 6px;
            flex-wrap: wrap;
        }
        .btn-share-res {
            background: var(--teal);
            color: #ffffff;
        }
        .btn-share-res:hover { background: #0f766e; }

        .btn-export-json {
            background: #475569;
            color: #ffffff;
        }
        .btn-export-json:hover { background: #334155; }

        .solutions-list {
            display: flex;
            flex-direction: column;
            gap: 14px;
        }
        .sol-card {
            background: var(--bg-card);
            border: 1.5px solid var(--border-color);
            border-radius: 9px;
            padding: 16px;
        }
        .sol-header {
            display: flex;
            align-items: center;
            justify-content: space-between;
            margin-bottom: 10px;
            padding-bottom: 6px;
            border-bottom: 1px solid var(--border-color);
            flex-wrap: wrap;
            gap: 6px;
        }
        .sol-qnum {
            font-size: 14.5px;
            font-weight: 800;
            display: flex;
            align-items: center;
            gap: 6px;
            flex-wrap: wrap;
        }
        .sol-tag {
            font-size: 11.5px;
            font-weight: 800;
            padding: 2px 8px;
            border-radius: 5px;
        }
        .sol-tag.tag-correct { background: var(--success-light); color: var(--success); }
        .sol-tag.tag-partial { background: #fef3c7; color: #b45309; }
        .sol-tag.tag-incorrect { background: var(--danger-light); color: var(--danger); }
        .sol-tag.tag-unattempted { background: #f1f5f9; color: var(--text-muted); }

        .sol-qtext {
            font-size: 14.5px;
            line-height: 1.55;
            margin-bottom: 12px;
        }
        .sol-options-box {
            display: flex;
            flex-direction: column;
            gap: 7px;
            margin-bottom: 14px;
        }
        .sol-opt-row {
            display: flex;
            align-items: center;
            gap: 9px;
            padding: 8px 12px;
            border-radius: 6px;
            border: 1.5px solid var(--border-color);
            font-size: 13.5px;
        }
        .sol-opt-row.is-correct {
            border-color: var(--success);
            background: #f0fdf4;
            font-weight: 700;
        }
        .sol-opt-row.is-missed-correct {
            border-color: #0d9488;
            background: #f0fdfa;
            font-weight: 700;
        }
        .sol-opt-row.is-wrong-selection {
            border-color: var(--danger);
            background: #fef2f2;
            font-weight: 700;
        }
        .sol-opt-badge {
            width: 22px;
            height: 22px;
            border-radius: 50%;
            display: flex;
            align-items: center;
            justify-content: center;
            font-size: 11.5px;
            font-weight: 800;
            background: #e2e8f0;
            flex-shrink: 0;
        }
        .sol-opt-badge.msq-box {
            border-radius: 5px;
        }
        .sol-opt-row.is-correct .sol-opt-badge {
            background: var(--success);
            color: #ffffff;
        }
        .sol-opt-row.is-missed-correct .sol-opt-badge {
            background: #0d9488;
            color: #ffffff;
        }
        .sol-opt-row.is-wrong-selection .sol-opt-badge {
            background: var(--danger);
            color: #ffffff;
        }

        .sol-exp-box {
            background: #f8fafc;
            border-left: 3.5px solid var(--teal);
            border-radius: 0 7px 7px 0;
            padding: 12px 14px;
            font-size: 13.5px;
            line-height: 1.55;
        }
        .sol-exp-title {
            font-size: 12px;
            font-weight: 800;
            color: var(--teal);
            text-transform: uppercase;
            letter-spacing: 0.5px;
            margin-bottom: 5px;
        }

        /* Toast Notice */
        #cbt-toast {
            position: fixed;
            bottom: 24px;
            left: 50%;
            transform: translateX(-50%);
            background: #0f172a;
            color: #ffffff;
            padding: 9px 18px;
            border-radius: 20px;
            font-size: 12.5px;
            font-weight: 700;
            z-index: 2000;
            display: none;
            box-shadow: 0 4px 12px rgba(0,0,0,0.2);
            animation: toast-fade 0.2s ease;
        }
        @keyframes toast-fade {
            from { opacity: 0; transform: translate(-50%, 10px); }
            to { opacity: 1; transform: translate(-50%, 0); }
        }
        @keyframes cbt-spin {
            0% { transform: rotate(0deg); }
            100% { transform: rotate(360deg); }
        }
        .btn-spinner {
            display: inline-block;
            width: 12px;
            height: 12px;
            border: 2px solid rgba(255,255,255,0.35);
            border-top-color: #ffffff;
            border-radius: 50%;
            animation: cbt-spin 0.6s linear infinite;
            margin-right: 6px;
            vertical-align: middle;
        }

        /* Mobile & Tablet Responsiveness */
        @media (max-width: 850px) {
            .btn-toggle-palette {
                display: inline-flex;
            }

            .cbt-side-panel {
                position: absolute;
                top: 0;
                right: 0;
                width: 85%;
                max-width: 310px;
                box-shadow: -4px 0 20px rgba(0,0,0,0.25);
                transform: translateX(100%);
                transition: transform 0.25s ease-in-out;
                z-index: 200;
            }
            .cbt-side-panel.open {
                transform: translateX(0);
            }
            .q-scroll-area {
                padding: 12px 14px;
            }
        }

        /* Print Media Styles */
        @media print {
            .cbt-header, .q-actions-bar, .results-actions-bar, .btn-hdr-action, .font-scale-group, #cbt-screen, #lobby-screen, #submit-modal, #qp-modal {
                display: none !important;
            }
            #results-screen {
                display: block !important;
                padding: 0;
                max-width: 100%;
            }
            .score-hero-card {
                background: #ffffff !important;
                color: #000000 !important;
                border: 2px solid #000000;
            }
            .score-number { color: #000000; }
            .sol-card {
                break-inside: avoid;
                page-break-inside: avoid;
                border: 1px solid #000000;
                margin-bottom: 12px;
            }
        }
""".trimEnd()
