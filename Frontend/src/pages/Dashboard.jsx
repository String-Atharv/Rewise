import { useState, useEffect } from 'react';
import { useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { streakApi, preferencesApi, quizApi, userApi } from '../api/api';
import { requestForToken, messaging } from '../firebase';
import { onMessage } from 'firebase/messaging';
import './Dashboard.css';

export default function Dashboard() {
    const { user } = useAuth();
    const navigate = useNavigate();
    const [streak, setStreak] = useState(null);
    const [preferences, setPreferences] = useState([]);
    const [loading, setLoading] = useState(true);
    const [quizLoading, setQuizLoading] = useState(false);
    const [error, setError] = useState('');
    const [showQuizModal, setShowQuizModal] = useState(false);

    useEffect(() => {
        loadData();
        setupNotifications();
    }, []);

    const setupNotifications = async () => {
        try {
            const token = await requestForToken();
            if (token) {
                await userApi.registerToken(token);
            }

            // Listen for foreground messages
            onMessage(messaging, (payload) => {
                console.log('Message received. ', payload);
                // Optionally show a toast here?
                // For now, just let system notification handle it if implemented or standard behavior
            });
        } catch (err) {
            console.error("Notification setup failed", err);
        }
    };

    const hasPreference = preferences.length > 0;
    const activePref = preferences.find(p => p.active);

    // Auto-popup logic
    useEffect(() => {
        if (!activePref?.preferredTime) return;

        const checkTime = () => {
            const now = new Date();
            const [prefHour, prefMinute] = activePref.preferredTime.split(':').map(Number);

            if (now.getHours() === prefHour && now.getMinutes() === prefMinute) {
                // Check if we already showed it this session/minute to avoid spam
                const lastShown = sessionStorage.getItem('lastQuizModalShown');
                const nowStr = `${now.getHours()}:${now.getMinutes()}`;

                if (lastShown !== nowStr) {
                    setShowQuizModal(true);
                    sessionStorage.setItem('lastQuizModalShown', nowStr);
                }
            }
        };

        const interval = setInterval(checkTime, 5000); // Check every 5s
        checkTime(); // Check immediately

        return () => clearInterval(interval);
    }, [activePref]);

    const loadData = async () => {
        setLoading(true);
        try {
            const [streakData, prefData] = await Promise.all([
                streakApi.get().catch(() => ({ currentStreak: 0, longestStreak: 0 })),
                preferencesApi.getAll().catch(() => []),
            ]);
            setStreak(streakData);
            setPreferences(prefData);
        } catch (err) {
            setError(err.message);
        } finally {
            setLoading(false);
        }
    };

    const handleStartQuiz = async () => {
        setQuizLoading(true);
        setError('');
        try {
            const quiz = await quizApi.generateDaily();
            navigate('/quiz', { state: { quiz } });
        } catch (err) {
            setError(err.message || 'Failed to generate quiz');
        } finally {
            setQuizLoading(false);
            setShowQuizModal(false);
        }
    };

    if (loading) {
        return (
            <div className="loading-screen">
                <div className="spinner" />
                <p>Loading your dashboard...</p>
            </div>
        );
    }

    return (
        <div className="dashboard-page">
            <div className="container">
                {/* Header */}
                <div className="dashboard-header fade-in-up">
                    <div>
                        <p className="greeting">Good {getTimeOfDay()},</p>
                        <h1 className="user-name">{user?.name || 'Learner'}</h1>
                    </div>
                    <div className="avatar">
                        {(user?.name || 'U').charAt(0).toUpperCase()}
                    </div>
                </div>

                {/* Streak Card */}
                <div className="streak-card card fade-in-up" style={{ animationDelay: '0.1s' }}>
                    <div className="streak-flames">
                        <span className="flame-icon">🔥</span>
                        <div className="streak-info">
                            <span className="streak-count">{streak?.currentStreak || 0}</span>
                            <span className="streak-label">day streak</span>
                        </div>
                    </div>
                    <div className="streak-best">
                        <span className="streak-best-label">Best</span>
                        <span className="streak-best-count">{streak?.longestStreak || 0}</span>
                    </div>
                </div>

                {/* Daily Quiz Card */}
                {hasPreference ? (
                    <div className="quiz-hero-card card fade-in-up" style={{ animationDelay: '0.2s' }}>
                        <div className="quiz-hero-content">
                            <div className="quiz-hero-badge">
                                <span>📚</span>
                                <span>{activePref?.topicName}</span>
                            </div>
                            <h2>Daily Quiz</h2>
                            <p>Your daily challenge is waiting!</p>

                            {activePref && (
                                <div className="study-progress">
                                    <div className="progress-text">
                                        <span>Study Plan</span>
                                        <span>{activePref.durationDays} days</span>
                                    </div>
                                    <div className="progress-bar">
                                        <div
                                            className="progress-fill"
                                            style={{
                                                width: `${Math.min(100, getStudyProgress(activePref))}%`,
                                            }}
                                        />
                                    </div>
                                </div>
                            )}

                            {error && <div className="alert alert-error" style={{ marginTop: 12 }}>{error}</div>}

                            <button
                                className="btn btn-primary quiz-start-btn"
                                onClick={handleStartQuiz}
                                disabled={quizLoading}
                            >
                                {quizLoading ? (
                                    <>
                                        <div className="spinner" style={{ width: 20, height: 20, borderWidth: 2 }} />
                                        Generating...
                                    </>
                                ) : (
                                    <>
                                        <svg width="20" height="20" viewBox="0 0 24 24" fill="currentColor"><polygon points="5 3 19 12 5 21 5 3" /></svg>
                                        Start Quiz
                                    </>
                                )}
                            </button>
                        </div>
                    </div>
                ) : (
                    <div className="setup-card card fade-in-up" style={{ animationDelay: '0.2s' }}>
                        <div className="setup-icon">🎯</div>
                        <h2>Set Up Your Study Plan</h2>
                        <p>Choose a topic and start your personalized learning journey</p>
                        <button className="btn btn-primary" onClick={() => navigate('/setup')}>
                            Get Started
                        </button>
                    </div>
                )}

                {/* Quick Stats */}
                {hasPreference && (
                    <div className="quick-actions fade-in-up" style={{ animationDelay: '0.3s' }}>
                        <div className="stat-card card" onClick={() => navigate('/history')}>
                            <span className="stat-icon">📊</span>
                            <span className="stat-label">View History</span>
                            <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2"><polyline points="9 18 15 12 9 6" /></svg>
                        </div>
                        <div className="stat-card card" onClick={() => navigate('/preferences')}>
                            <span className="stat-icon">⚙️</span>
                            <span className="stat-label">Study Plan</span>
                            <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2"><polyline points="9 18 15 12 9 6" /></svg>
                        </div>
                    </div>
                )}

                {/* Quiz Ready Modal */}
                {showQuizModal && (
                    <div className="quiz-ready-overlay">
                        <div className="quiz-ready-modal">
                            <span className="ready-icon">⏰</span>
                            <h2>It's Time!</h2>
                            <p>Ready for your daily <strong>{activePref?.topicName}</strong> quiz?</p>
                            <div className="modal-actions">
                                <button className="btn-later" onClick={() => setShowQuizModal(false)}>Later</button>
                                <button className="btn-start-now" onClick={handleStartQuiz} disabled={quizLoading}>
                                    {quizLoading ? 'Loading...' : 'Start Now'}
                                </button>
                            </div>
                        </div>
                    </div>
                )}

                {/* Spacer for navbar */}
                <div style={{ height: 80 }} />
            </div>
        </div>
    );
}

function getTimeOfDay() {
    const hour = new Date().getHours();
    if (hour < 12) return 'morning';
    if (hour < 17) return 'afternoon';
    return 'evening';
}

function getStudyProgress(pref) {
    if (!pref?.startDate || !pref?.durationDays) return 0;
    const start = new Date(pref.startDate);
    const today = new Date();
    const daysPassed = Math.floor((today - start) / (1000 * 60 * 60 * 24));
    return (daysPassed / pref.durationDays) * 100;
}
