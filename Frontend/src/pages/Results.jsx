import { useLocation, useNavigate, useParams } from 'react-router-dom';
import './Results.css';

export default function Results() {
    const { id } = useParams();
    const location = useLocation();
    const navigate = useNavigate();
    const result = location.state?.result;

    if (!result) {
        navigate('/');
        return null;
    }

    const { score, totalQuestions, attempts, streak, topicName } = result;
    const percentage = Math.round((score / totalQuestions) * 100);

    const getGrade = () => {
        if (percentage >= 90) return { emoji: '🏆', label: 'Outstanding!', color: 'var(--success)' };
        if (percentage >= 70) return { emoji: '🌟', label: 'Great Job!', color: 'var(--accent)' };
        if (percentage >= 50) return { emoji: '💪', label: 'Good Effort!', color: 'var(--warning)' };
        return { emoji: '📚', label: 'Keep Learning!', color: 'var(--error)' };
    };

    const grade = getGrade();

    return (
        <div className="results-page">
            <div className="container">
                {/* Score Hero */}
                <div className="score-hero fade-in-up">
                    <div className="score-emoji">{grade.emoji}</div>
                    <h1 className="score-label">{grade.label}</h1>
                    <div className="score-circle">
                        <svg viewBox="0 0 120 120" className="score-ring">
                            <circle cx="60" cy="60" r="52" fill="none" stroke="var(--border)" strokeWidth="8" />
                            <circle
                                cx="60" cy="60" r="52"
                                fill="none"
                                stroke={grade.color}
                                strokeWidth="8"
                                strokeLinecap="round"
                                strokeDasharray={`${(percentage / 100) * 327} 327`}
                                transform="rotate(-90 60 60)"
                                className="score-ring-fill"
                            />
                        </svg>
                        <div className="score-value">
                            <span className="score-number">{score}</span>
                            <span className="score-total">/ {totalQuestions}</span>
                        </div>
                    </div>
                    <p className="score-percentage">{percentage}% correct</p>
                </div>

                {/* Streak */}
                {streak && (
                    <div className="result-streak card fade-in-up" style={{ animationDelay: '0.1s' }}>
                        <div className="result-streak-info">
                            <span className="streak-flame">🔥</span>
                            <div>
                                <p className="result-streak-count">{streak.currentStreak} day streak</p>
                                <p className="result-streak-best">Best: {streak.longestStreak} days</p>
                            </div>
                        </div>
                    </div>
                )}

                {/* Breakdown */}
                <div className="breakdown-section fade-in-up" style={{ animationDelay: '0.2s' }}>
                    <h2 className="section-title">Question Breakdown</h2>
                    <div className="breakdown-list">
                        {attempts?.map((attempt, index) => (
                            <div key={index} className={`breakdown-item card ${attempt.correct ? 'correct' : 'wrong'}`}>
                                <div className="breakdown-header">
                                    <span className={`result-badge ${attempt.correct ? 'badge-correct' : 'badge-wrong'}`}>
                                        {attempt.correct ? '✓' : '✗'}
                                    </span>
                                    <span className="breakdown-q">Q{index + 1}</span>
                                </div>
                                <p className="breakdown-question">{attempt.questionText}</p>
                                <div className="breakdown-answers">
                                    <div className={`answer-row ${attempt.correct ? 'correct' : 'wrong'}`}>
                                        <span className="answer-label">Your answer:</span>
                                        <span className="answer-value">{attempt.selectedOption}</span>
                                    </div>
                                    {!attempt.correct && (
                                        <div className="answer-row correct">
                                            <span className="answer-label">Correct:</span>
                                            <span className="answer-value">{attempt.correctOption}</span>
                                        </div>
                                    )}
                                </div>
                                {attempt.explanation && (
                                    <p className="breakdown-explanation">{attempt.explanation}</p>
                                )}
                            </div>
                        ))}
                    </div>
                </div>

                {/* Actions */}
                <div className="results-actions fade-in-up" style={{ animationDelay: '0.3s' }}>
                    <button className="btn btn-primary" onClick={() => navigate('/')}>
                        Back to Dashboard
                    </button>
                    <button className="btn btn-outline" onClick={() => navigate('/history')}>
                        View History
                    </button>
                </div>

                <div style={{ height: 100 }} />
            </div>
        </div>
    );
}
