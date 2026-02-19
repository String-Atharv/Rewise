import { useState, useEffect, useCallback, useRef } from 'react';
import { useLocation, useNavigate } from 'react-router-dom';
import { quizApi } from '../api/api';
import './Quiz.css';

export default function Quiz() {
    const location = useLocation();
    const navigate = useNavigate();
    const quiz = location.state?.quiz;

    const [currentIndex, setCurrentIndex] = useState(0);
    const [answers, setAnswers] = useState({});
    const [selectedOption, setSelectedOption] = useState(null);
    const [timeLeft, setTimeLeft] = useState(300); // 5 minutes
    const [submitting, setSubmitting] = useState(false);
    const [error, setError] = useState('');
    const timerRef = useRef(null);

    useEffect(() => {
        if (!quiz) {
            navigate('/');
            return;
        }
        timerRef.current = setInterval(() => {
            setTimeLeft((prev) => {
                if (prev <= 1) {
                    clearInterval(timerRef.current);
                    handleAutoSubmit();
                    return 0;
                }
                return prev - 1;
            });
        }, 1000);
        return () => clearInterval(timerRef.current);
    }, []);

    const handleAutoSubmit = useCallback(() => {
        handleSubmit(true);
    }, []);

    if (!quiz) return null;

    const questions = quiz.questions || [];
    const currentQuestion = questions[currentIndex];
    const isLast = currentIndex === questions.length - 1;
    const allAnswered = Object.keys(answers).length === questions.length;

    const options = [
        { key: 'A', text: currentQuestion?.optionA },
        { key: 'B', text: currentQuestion?.optionB },
        { key: 'C', text: currentQuestion?.optionC },
        { key: 'D', text: currentQuestion?.optionD },
    ];

    const handleOptionSelect = (key) => {
        setSelectedOption(key);
        setAnswers((prev) => ({
            ...prev,
            [currentQuestion.id]: key,
        }));
    };

    const handleNext = () => {
        if (currentIndex < questions.length - 1) {
            setCurrentIndex(currentIndex + 1);
            setSelectedOption(answers[questions[currentIndex + 1]?.id] || null);
        }
    };

    const handlePrev = () => {
        if (currentIndex > 0) {
            setCurrentIndex(currentIndex - 1);
            setSelectedOption(answers[questions[currentIndex - 1]?.id] || null);
        }
    };

    const handleSubmit = async (auto = false) => {
        if (!auto && !allAnswered) {
            setError('Please answer all questions before submitting');
            return;
        }
        clearInterval(timerRef.current);
        setSubmitting(true);
        setError('');
        try {
            const answerList = questions.map((q) => ({
                questionId: q.id,
                selectedOption: answers[q.id] || 'A',
            }));
            const result = await quizApi.submit(quiz.id, answerList);
            navigate(`/results/${quiz.id}`, { state: { result }, replace: true });
        } catch (err) {
            setError(err.message || 'Failed to submit quiz');
            setSubmitting(false);
        }
    };

    const minutes = Math.floor(timeLeft / 60);
    const seconds = timeLeft % 60;
    const timerWarning = timeLeft < 60;

    return (
        <div className="quiz-page">
            <div className="container">
                {/* Timer */}
                <div className="quiz-timer-bar fade-in">
                    <div className={`timer-pill ${timerWarning ? 'timer-warning' : ''}`}>
                        <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2"><circle cx="12" cy="12" r="10" /><polyline points="12 6 12 12 16 14" /></svg>
                        <span>
                            {String(minutes).padStart(2, '0')}:{String(seconds).padStart(2, '0')}
                        </span>
                    </div>
                    <span className="quiz-progress-text">
                        {currentIndex + 1} / {questions.length}
                    </span>
                </div>

                {/* Progress Bar */}
                <div className="quiz-progress-bar fade-in">
                    <div
                        className="quiz-progress-fill"
                        style={{ width: `${((currentIndex + 1) / questions.length) * 100}%` }}
                    />
                </div>

                {/* Question Card */}
                <div className="question-card card fade-in-up" key={currentIndex}>
                    <h2 className="question-label">Question {currentIndex + 1}</h2>
                    <p className="question-text">{currentQuestion?.questionText}</p>

                    <div className="options-grid">
                        {options.map((opt) => (
                            <button
                                key={opt.key}
                                className={`option-btn ${selectedOption === opt.key ? 'selected' : ''}`}
                                onClick={() => handleOptionSelect(opt.key)}
                            >
                                <span className="option-key">{opt.key}</span>
                                <span className="option-text">{opt.text}</span>
                            </button>
                        ))}
                    </div>
                </div>

                {error && <div className="alert alert-error" style={{ marginBottom: 16 }}>{error}</div>}

                {/* Navigation */}
                <div className="quiz-nav fade-in-up" style={{ animationDelay: '0.1s' }}>
                    <button
                        className="btn btn-outline nav-btn"
                        onClick={handlePrev}
                        disabled={currentIndex === 0}
                    >
                        Previous
                    </button>

                    {isLast ? (
                        <button
                            className="btn btn-primary nav-btn"
                            onClick={() => handleSubmit(false)}
                            disabled={submitting}
                        >
                            {submitting ? (
                                <>
                                    <div className="spinner" style={{ width: 18, height: 18, borderWidth: 2 }} />
                                    Submitting...
                                </>
                            ) : (
                                'Submit'
                            )}
                        </button>
                    ) : (
                        <button
                            className="btn btn-primary nav-btn"
                            onClick={handleNext}
                            disabled={!selectedOption}
                        >
                            Next
                        </button>
                    )}
                </div>

                {/* Question Dots */}
                <div className="question-dots fade-in">
                    {questions.map((q, i) => (
                        <button
                            key={q.id}
                            className={`dot ${i === currentIndex ? 'active' : ''} ${answers[q.id] ? 'answered' : ''}`}
                            onClick={() => {
                                setCurrentIndex(i);
                                setSelectedOption(answers[q.id] || null);
                            }}
                        />
                    ))}
                </div>
            </div>
        </div>
    );
}
