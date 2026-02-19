const BASE_URL = '/api';

function getToken() {
    return localStorage.getItem('rewise_token');
}

async function request(endpoint, options = {}) {
    const token = getToken();
    const headers = {
        'Content-Type': 'application/json',
        ...(token && { Authorization: `Bearer ${token}` }),
        ...options.headers,
    };

    const response = await fetch(`${BASE_URL}${endpoint}`, {
        ...options,
        headers,
    });

    if (!response.ok) {
        const error = await response.json().catch(() => ({ message: 'Something went wrong' }));
        throw new Error(error.message || `HTTP ${response.status}`);
    }

    if (response.status === 204) return null;
    return response.json();
}

// ─── User ───
export const userApi = {
    registerToken: (token) => request('/user/register-token', { method: 'POST', body: JSON.stringify({ token }) }),
};

// ─── Auth ───
export const authApi = {
    register: (data) => request('/auth/register', { method: 'POST', body: JSON.stringify(data) }),
    login: (data) => request('/auth/login', { method: 'POST', body: JSON.stringify(data) }),
};

// ─── Topics ───
export const topicsApi = {
    getAll: () => request('/topics'),
    getById: (id) => request(`/topics/${id}`),
};

// ─── Preferences ───
export const preferencesApi = {
    create: (data) => request('/preferences', { method: 'POST', body: JSON.stringify(data) }),
    getAll: () => request('/preferences'),
    update: (id, data) => request(`/preferences/${id}`, { method: 'PUT', body: JSON.stringify(data) }),
    activate: (id) => request(`/preferences/${id}/activate`, { method: 'PUT' }),
    delete: (id) => request(`/preferences/${id}`, { method: 'DELETE' }),
};

// ─── Quiz ───
export const quizApi = {
    generateDaily: () => request('/quiz/daily', { method: 'POST' }),
    submit: (id, answers) => request(`/quiz/${id}/submit`, { method: 'POST', body: JSON.stringify({ answers }) }),
    getById: (id) => request(`/quiz/${id}`),
    getAll: () => request('/quiz'),
};

// ─── Streak ───
export const streakApi = {
    get: () => request('/streak'),
};
