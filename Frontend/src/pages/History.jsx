import { useState, useEffect } from 'react';
import { useNavigate } from 'react-router-dom';
import { quizApi } from '../api/api';
import './History.css';

export default function History() {
    const navigate = useNavigate();
    const [quizzes, setQuizzes] = useState([]);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState('');

    useEffect(() => {
        loadQuizzes();
    }, []);

    const loadQuizzes = async () => {
        try {
            const data = await quizApi.getAll();
            setQuizzes(data);
        } catch (err) {
            setError(err.message);
        } finally {
            setLoading(false);
        }
    };

    if (loading) {
        return (
            <div className="loading-screen">
                <div className="spinner" />
                <p>Loading quiz history...</p>
            </div>
        );
    }

    return (
        <div className="history-page">
            <div className="container">
                <div className="history-header fade-in-up">
                    <button className="btn-ghost" onClick={() => navigate(-1)}>
                        <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2"><polyline points="15 18 9 12 15 6" /></svg>
                        Back
                    </button>
                    <h1>Quiz History</h1>
                    <p>{quizzes.length} quizzes completed</p>
                </div>

                {error && <div className="alert alert-error">{error}</div>}

                {quizzes.length === 0 ? (
                    <div className="empty-state fade-in-up" style={{ animationDelay: '0.1s' }}>
                        <span className="empty-icon">📝</span>
                        <h2>No quizzes yet</h2>
                        <p>Complete your first daily quiz to see it here</p>
                        <button className="btn btn-primary" onClick={() => navigate('/')}>
                            Take a Quiz
                        </button>
                    </div>
                ) : (
                    <div className="history-list">
                        {quizzes.map((quiz, index) => {
                            const percentage = quiz.totalQuestions > 0
                                ? Math.round((quiz.score / quiz.totalQuestions) * 100)
                                : 0;
                            const isCompleted = quiz.status === 'COMPLETED';

                            return (
                                <div
                                    key={quiz.id}
                                    className="history-card card fade-in-up"
                                    style={{ animationDelay: `${0.05 * index}s` }}
                                >
                                    <div className="history-card-top">
                                        <div className="history-card-info">
                                            <span className="history-topic">{quiz.topicName || 'Daily Mix'}</span>
                                            <span className="history-date">
                                                {formatDate(quiz.createdAt)}
                                            </span>
                                        </div>
                                        {isCompleted ? (
                                            <div className={`history-score ${getScoreClass(percentage)}`}>
                                                {percentage}%
                                            </div>
                                        ) : (
                                            <span className="pill pill-outline">Pending</span>
                                        )}
                                    </div>

                                    {isCompleted && (
                                        <div className="history-bar-wrapper">
                                            <div className="history-bar">
                                                <div
                                                    className={`history-bar-fill ${getScoreClass(percentage)}`}
                                                    style={{ width: `${percentage}%` }}
                                                />
                                            </div>
                                            <span className="history-detail">
                                                {quiz.score}/{quiz.totalQuestions} correct
                                            </span>
                                        </div>
                                    )}
                                </div>
                            );
                        })}
                    </div>
                )}

                <div style={{ height: 100 }} />
            </div>
        </div>
    );
}

function formatDate(dateStr) {
    if (!dateStr) return '';
    const date = new Date(dateStr);
    const now = new Date();
    const diff = Math.floor((now - date) / (1000 * 60 * 60 * 24));

    if (diff === 0) return 'Today';
    if (diff === 1) return 'Yesterday';
    if (diff < 7) return `${diff} days ago`;

    return date.toLocaleDateString('en-US', {
        month: 'short',
        day: 'numeric',
        year: date.getFullYear() !== now.getFullYear() ? 'numeric' : undefined,
    });
}

function getScoreClass(pct) {
    if (pct >= 80) return 'score-high';
    if (pct >= 50) return 'score-mid';
    return 'score-low';
}
