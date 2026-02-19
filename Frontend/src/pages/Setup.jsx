import { useState, useMemo, useCallback, useRef } from 'react';
import { useNavigate } from 'react-router-dom';
import { preferencesApi } from '../api/api';
import './Setup.css';

const DIFFICULTIES = ['EASY', 'MEDIUM', 'HARD'];
const DIFFICULTY_INFO = {
    EASY: { emoji: '🌱', label: 'Easy', desc: 'Gentle introduction' },
    MEDIUM: { emoji: '🌿', label: 'Medium', desc: 'Balanced challenge' },
    HARD: { emoji: '🔥', label: 'Hard', desc: 'Deep dive' },
};

const DURATION_PRESETS = [
    { days: 7, label: 'Sprint', emoji: '⚡' },
    { days: 30, label: 'Standard', emoji: '📚' },
    { days: 60, label: 'Deep Dive', emoji: '🧠' },
];

function getConceptEstimate(days) {
    if (days <= 7) return { count: 8, label: 'Essential only' };
    if (days <= 21) return { count: 15, label: 'Core + Intermediate' };
    if (days <= 60) return { count: 20, label: 'Comprehensive' };
    return { count: 25, label: 'Deep coverage' };
}

function pad(n) {
    return String(n).padStart(2, '0');
}

function to24(hour, period) {
    if (period === 'AM') return hour === 12 ? 0 : hour;
    return hour === 12 ? 12 : hour + 12;
}

function TimePicker({ value, onChange }) {
    const [h24, m] = value.split(':').map(Number);
    const period = h24 >= 12 ? 'PM' : 'AM';
    const hour12 = h24 % 12 || 12;
    const minute = m;

    const [editHour, setEditHour] = useState(null);
    const [editMin, setEditMin] = useState(null);
    const [hourAnim, setHourAnim] = useState('');
    const [minAnim, setMinAnim] = useState('');
    const hourKey = useRef(0);
    const minKey = useRef(0);

    const update = useCallback((newHour12, newMinute, newPeriod) => {
        const h = to24(newHour12, newPeriod);
        onChange(`${pad(h)}:${pad(newMinute)}`);
    }, [onChange]);

    const incHour = () => {
        setHourAnim('slide-up');
        hourKey.current++;
        const next = hour12 === 12 ? 1 : hour12 + 1;
        update(next, minute, period);
    };
    const decHour = () => {
        setHourAnim('slide-down');
        hourKey.current++;
        const next = hour12 === 1 ? 12 : hour12 - 1;
        update(next, minute, period);
    };
    const incMin = () => {
        setMinAnim('slide-up');
        minKey.current++;
        const next = (minute + 5) % 60;
        update(hour12, next, period);
    };
    const decMin = () => {
        setMinAnim('slide-down');
        minKey.current++;
        const next = (minute - 5 + 60) % 60;
        update(hour12, next, period);
    };
    const togglePeriod = () => {
        const newPeriod = period === 'AM' ? 'PM' : 'AM';
        update(hour12, minute, newPeriod);
    };

    const commitHour = (val) => {
        const n = parseInt(val, 10);
        const clamped = isNaN(n) ? hour12 : Math.max(1, Math.min(12, n));
        update(clamped, minute, period);
        setEditHour(null);
    };

    const commitMin = (val) => {
        const n = parseInt(val, 10);
        const clamped = isNaN(n) ? minute : Math.max(0, Math.min(59, n));
        update(hour12, clamped, period);
        setEditMin(null);
    };

    return (
        <div className="tp-card card">
            <div className="tp-columns">
                {/* Hour */}
                <div className="tp-col">
                    <button className="tp-arrow" onClick={incHour} aria-label="Increase hour">
                        <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2.5"><polyline points="18 15 12 9 6 15" /></svg>
                    </button>
                    <div className="tp-value-wrap">
                        {editHour !== null ? (
                            <input
                                className="tp-value tp-editable"
                                type="text"
                                inputMode="numeric"
                                maxLength={2}
                                value={editHour}
                                onChange={(e) => setEditHour(e.target.value.replace(/\D/g, '').slice(0, 2))}
                                onBlur={(e) => commitHour(e.target.value)}
                                onKeyDown={(e) => { if (e.key === 'Enter') commitHour(e.target.value); }}
                                autoFocus
                            />
                        ) : (
                            <span
                                key={hourKey.current}
                                className={`tp-value tp-clickable ${hourAnim}`}
                                onClick={() => setEditHour(String(hour12))}
                                onAnimationEnd={() => setHourAnim('')}
                            >
                                {pad(hour12)}
                            </span>
                        )}
                    </div>
                    <button className="tp-arrow" onClick={decHour} aria-label="Decrease hour">
                        <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2.5"><polyline points="6 9 12 15 18 9" /></svg>
                    </button>
                </div>

                <span className="tp-sep">:</span>

                {/* Minute */}
                <div className="tp-col">
                    <button className="tp-arrow" onClick={incMin} aria-label="Increase minute">
                        <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2.5"><polyline points="18 15 12 9 6 15" /></svg>
                    </button>
                    <div className="tp-value-wrap">
                        {editMin !== null ? (
                            <input
                                className="tp-value tp-editable"
                                type="text"
                                inputMode="numeric"
                                maxLength={2}
                                value={editMin}
                                onChange={(e) => setEditMin(e.target.value.replace(/\D/g, '').slice(0, 2))}
                                onBlur={(e) => commitMin(e.target.value)}
                                onKeyDown={(e) => { if (e.key === 'Enter') commitMin(e.target.value); }}
                                autoFocus
                            />
                        ) : (
                            <span
                                key={minKey.current}
                                className={`tp-value tp-clickable ${minAnim}`}
                                onClick={() => setEditMin(String(minute))}
                                onAnimationEnd={() => setMinAnim('')}
                            >
                                {pad(minute)}
                            </span>
                        )}
                    </div>
                    <button className="tp-arrow" onClick={decMin} aria-label="Decrease minute">
                        <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2.5"><polyline points="6 9 12 15 18 9" /></svg>
                    </button>
                </div>

                {/* AM/PM */}
                <div className="tp-col tp-period-col">
                    <button
                        className={`tp-period-btn ${period === 'AM' ? 'active' : ''}`}
                        onClick={() => { if (period !== 'AM') togglePeriod(); }}
                    >AM</button>
                    <button
                        className={`tp-period-btn ${period === 'PM' ? 'active' : ''}`}
                        onClick={() => { if (period !== 'PM') togglePeriod(); }}
                    >PM</button>
                </div>
            </div>
        </div>
    );
}

export default function Setup() {
    const navigate = useNavigate();
    const [topicName, setTopicName] = useState('');
    const [difficulty, setDifficulty] = useState('MEDIUM');
    const [duration, setDuration] = useState(30);
    const [preferredTime, setPreferredTime] = useState('08:00');
    const [saving, setSaving] = useState(false);
    const [error, setError] = useState('');
    const [generatingStep, setGeneratingStep] = useState('');

    const conceptEstimate = useMemo(() => getConceptEstimate(duration), [duration]);
    const trimmedTopic = topicName.trim();

    const formattedTime = useMemo(() => {
        const [h, m] = preferredTime.split(':').map(Number);
        const period = h >= 12 ? 'PM' : 'AM';
        const h12 = h % 12 || 12;
        return `${h12}:${pad(m)} ${period}`;
    }, [preferredTime]);

    const handleSave = async () => {
        if (!trimmedTopic) {
            setError('Please enter a topic name');
            return;
        }
        setSaving(true);
        setError('');
        setGeneratingStep('Saving your preferences...');
        try {
            setGeneratingStep('Generating AI-powered study concepts...');
            await preferencesApi.create({
                topicName: trimmedTopic,
                difficulty,
                durationDays: duration,
                preferredTime: preferredTime + ':00',
            });
            setGeneratingStep('Plan ready! Redirecting...');
            setTimeout(() => navigate('/'), 800);
        } catch (err) {
            setError(err.message || 'Failed to save preference');
            setSaving(false);
            setGeneratingStep('');
        }
    };

    if (saving) {
        return (
            <div className="generating-screen">
                <div className="generating-orb">
                    <div className="orb-ring" />
                    <div className="orb-ring orb-ring-2" />
                    <div className="orb-core">✨</div>
                </div>
                <h2 className="generating-title">{generatingStep}</h2>
                <p className="generating-sub">
                    Creating {conceptEstimate.count} concepts for <strong>{trimmedTopic}</strong>
                </p>
                <div className="generating-bar">
                    <div className="generating-bar-fill" />
                </div>
            </div>
        );
    }

    return (
        <div className="setup-page">
            <div className="container">
                <div className="setup-header fade-in-up">
                    <button className="btn-ghost" onClick={() => navigate(-1)}>
                        <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2"><polyline points="15 18 9 12 15 6" /></svg>
                        Back
                    </button>
                    <h1>Study Plan</h1>
                    <p>Enter your topic and customize your learning journey</p>
                </div>

                {/* ─── Step 1: Topic Name Input ─── */}
                <section className="setup-section fade-in-up" style={{ animationDelay: '0.1s' }}>
                    <div className="section-label">
                        <span className="step-number">1</span>
                        <h2 className="section-title">What do you want to learn?</h2>
                    </div>
                    <div className="topic-input-wrapper">
                        <span className="topic-input-icon">📘</span>
                        <input
                            type="text"
                            className="topic-input"
                            placeholder="e.g. Java, Machine Learning, React..."
                            value={topicName}
                            onChange={(e) => setTopicName(e.target.value)}
                            autoFocus
                        />
                    </div>
                    {trimmedTopic && (
                        <p className="topic-hint fade-in">
                            AI will generate tailored concepts for <strong>"{trimmedTopic}"</strong>
                        </p>
                    )}
                </section>

                {/* ─── Step 2: Difficulty ─── */}
                <section className="setup-section fade-in-up" style={{ animationDelay: '0.15s' }}>
                    <div className="section-label">
                        <span className="step-number">2</span>
                        <h2 className="section-title">Difficulty Level</h2>
                    </div>
                    <div className="difficulty-grid">
                        {DIFFICULTIES.map((d) => (
                            <button
                                key={d}
                                className={`difficulty-btn ${difficulty === d ? 'selected' : ''}`}
                                onClick={() => setDifficulty(d)}
                            >
                                <span className="diff-emoji">{DIFFICULTY_INFO[d].emoji}</span>
                                <span className="diff-label">{DIFFICULTY_INFO[d].label}</span>
                                <span className="diff-desc">{DIFFICULTY_INFO[d].desc}</span>
                            </button>
                        ))}
                    </div>
                </section>

                {/* ─── Step 3: Duration ─── */}
                <section className="setup-section fade-in-up" style={{ animationDelay: '0.2s' }}>
                    <div className="section-label">
                        <span className="step-number">3</span>
                        <h2 className="section-title">Study Duration</h2>
                    </div>

                    <div className="preset-grid">
                        {DURATION_PRESETS.map((preset) => (
                            <button
                                key={preset.days}
                                className={`preset-btn ${duration === preset.days ? 'selected' : ''}`}
                                onClick={() => setDuration(preset.days)}
                            >
                                <span className="preset-emoji">{preset.emoji}</span>
                                <span className="preset-days">{preset.days}d</span>
                                <span className="preset-label">{preset.label}</span>
                            </button>
                        ))}
                    </div>

                    <div className="duration-card card">
                        <div className="duration-display">
                            <span className="duration-value">{duration}</span>
                            <span className="duration-unit">days</span>
                        </div>
                        <input
                            type="range"
                            min="7"
                            max="90"
                            step="1"
                            value={duration}
                            onChange={(e) => setDuration(Number(e.target.value))}
                            className="duration-slider"
                        />
                        <div className="duration-labels">
                            <span>7 days</span>
                            <span>90 days</span>
                        </div>
                    </div>
                </section>

                {/* ─── Step 4: Preferred Time ─── */}
                <section className="setup-section fade-in-up" style={{ animationDelay: '0.25s' }}>
                    <div className="section-label">
                        <span className="step-number">4</span>
                        <h2 className="section-title">Preferred Study Time</h2>
                    </div>
                    <TimePicker value={preferredTime} onChange={setPreferredTime} />
                </section>

                {/* ─── Plan Summary ─── */}
                {trimmedTopic && (
                    <section className="plan-summary fade-in-up" style={{ animationDelay: '0.3s' }}>
                        <h3 className="summary-title">Your Plan</h3>
                        <div className="summary-grid">
                            <div className="summary-item">
                                <span className="summary-icon">📘</span>
                                <div>
                                    <span className="summary-label">Topic</span>
                                    <span className="summary-value">{trimmedTopic}</span>
                                </div>
                            </div>
                            <div className="summary-item">
                                <span className="summary-icon">{DIFFICULTY_INFO[difficulty].emoji}</span>
                                <div>
                                    <span className="summary-label">Difficulty</span>
                                    <span className="summary-value">{DIFFICULTY_INFO[difficulty].label}</span>
                                </div>
                            </div>
                            <div className="summary-item">
                                <span className="summary-icon">📅</span>
                                <div>
                                    <span className="summary-label">Duration</span>
                                    <span className="summary-value">{duration} days</span>
                                </div>
                            </div>
                            <div className="summary-item">
                                <span className="summary-icon">🕐</span>
                                <div>
                                    <span className="summary-label">Daily quiz at</span>
                                    <span className="summary-value">{formattedTime}</span>
                                </div>
                            </div>
                        </div>
                    </section>
                )}

                {error && <div className="alert alert-error" style={{ marginBottom: 16 }}>{error}</div>}

                <button
                    className="btn btn-primary save-btn fade-in-up"
                    style={{ animationDelay: '0.35s' }}
                    onClick={handleSave}
                    disabled={saving || !trimmedTopic}
                >
                    Start Learning
                </button>

                <div style={{ height: 100 }} />
            </div>
        </div>
    );
}
