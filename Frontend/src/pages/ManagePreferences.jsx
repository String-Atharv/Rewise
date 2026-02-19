import { useState, useEffect } from 'react';
import { useNavigate } from 'react-router-dom';
import { preferencesApi } from '../api/api';
import './ManagePreferences.css';

export default function ManagePreferences() {
    const navigate = useNavigate();
    const [preferences, setPreferences] = useState([]);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState('');
    const [editingPref, setEditingPref] = useState(null);

    useEffect(() => {
        loadPreferences();
    }, []);

    const loadPreferences = async () => {
        try {
            const data = await preferencesApi.getAll();
            // Sort: Active first, then by date
            const sorted = data.sort((a, b) => (b.active ? 1 : 0) - (a.active ? 1 : 0));
            setPreferences(sorted);
        } catch (err) {
            setError('Failed to load preferences');
        } finally {
            setLoading(false);
        }
    };

    const handleActivate = async (id) => {
        try {
            await preferencesApi.activate(id);
            loadPreferences(); // Reload to reflect changes
        } catch (err) {
            setError(err.message || 'Failed to switch preference');
        }
    };

    const handleDelete = async (id) => {
        if (!window.confirm('Are you sure you want to delete this study plan?')) return;
        try {
            await preferencesApi.delete(id);
            setPreferences(prev => prev.filter(p => p.id !== id));
        } catch (err) {
            setError(err.message || 'Failed to delete preference');
        }
    };

    const handleEditSave = async (e) => {
        e.preventDefault();
        try {
            await preferencesApi.update(editingPref.id, {
                // We only allow editing difficulty and time for now, but API expects full object usually?
                // CreatePreferenceRequest requires topicName, difficulty, durationDays.
                // Let's pass existing values + updates.
                topicName: editingPref.topicName,
                difficulty: editingPref.difficulty,
                durationDays: editingPref.durationDays,
                preferredTime: editingPref.preferredTime
            });
            setEditingPref(null);
            loadPreferences();
        } catch (err) {
            setError(err.message || 'Failed to update preference');
        }
    };

    if (loading) return <div className="loading-screen"><div className="spinner" /></div>;

    return (
        <div className="preferences-page">
            <div className="preferences-header">
                <button className="back-btn" onClick={() => navigate(-1)} style={{ background: 'none', border: 'none', cursor: 'pointer', marginBottom: 10 }}>
                    <svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2"><polyline points="15 18 9 12 15 6" /></svg>
                </button>
                <h1>My Study Plans</h1>
                <p>Manage your learning paths</p>
            </div>

            <div className="preferences-list fade-in-up">
                {error && <div className="alert alert-error">{error}</div>}

                {preferences.length === 0 ? (
                    <div className="empty-state" style={{ textAlign: 'center', padding: 40, opacity: 0.7 }}>
                        <p>No study plans yet.</p>
                    </div>
                ) : (
                    preferences.map(pref => (
                        <div key={pref.id} className={`card pref-card ${pref.active ? 'active' : ''}`}>
                            <div className="pref-header">
                                <div>
                                    <div className="pref-topic">{pref.topicName}</div>
                                    <div className="pref-meta">
                                        <span className={`pref-badge ${pref.difficulty.toLowerCase()}`}>{pref.difficulty}</span>
                                        <span>• {pref.durationDays} days</span>
                                        <span>• {pref.preferredTime}</span>
                                    </div>
                                </div>
                                {pref.active && <span className="pref-badge" style={{ background: 'var(--text-primary)', color: 'var(--bg-primary)' }}>Active</span>}
                            </div>

                            <div className="pref-actions">
                                {!pref.active && (
                                    <button className="pref-btn pref-btn-primary" onClick={() => handleActivate(pref.id)}>
                                        Check In
                                    </button>
                                )}
                                <button className="pref-btn" onClick={() => setEditingPref(pref)}>Edit</button>
                                <button className="pref-btn pref-btn-danger" onClick={() => handleDelete(pref.id)}>Delete</button>
                            </div>
                        </div>
                    ))
                )}
            </div>

            <div className="add-pref-fab" onClick={() => navigate('/setup')}>
                <svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2"><line x1="12" y1="5" x2="12" y2="19" /><line x1="5" y1="12" x2="19" y2="12" /></svg>
            </div>

            {editingPref && (
                <div className="modal-overlay" onClick={() => setEditingPref(null)}>
                    <div className="edit-modal" onClick={e => e.stopPropagation()}>
                        <h2>Edit Plan</h2>
                        <form onSubmit={handleEditSave}>
                            <div className="form-group">
                                <label>Difficulty</label>
                                <select
                                    value={editingPref.difficulty}
                                    onChange={e => setEditingPref({ ...editingPref, difficulty: e.target.value })}
                                    className="input-field"
                                >
                                    <option value="EASY">Easy</option>
                                    <option value="MEDIUM">Medium</option>
                                    <option value="HARD">Hard</option>
                                </select>
                            </div>
                            <div className="form-group">
                                <label>Daily Quiz Time</label>
                                <input
                                    type="time"
                                    value={editingPref.preferredTime}
                                    onChange={e => setEditingPref({ ...editingPref, preferredTime: e.target.value })} // Setup.jsx handles time format carefully, assume simpler here or reuse logic
                                    className="input-field"
                                />
                            </div>
                            <div className="modal-actions">
                                <button type="button" className="btn btn-secondary" onClick={() => setEditingPref(null)}>Cancel</button>
                                <button type="submit" className="btn btn-primary">Save Changes</button>
                            </div>
                        </form>
                    </div>
                </div>
            )}
        </div>
    );
}
