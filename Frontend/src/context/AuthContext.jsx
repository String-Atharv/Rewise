import { createContext, useContext, useState, useEffect } from 'react';
import { authApi } from '../api/api';

const AuthContext = createContext(null);

export function AuthProvider({ children }) {
    const [user, setUser] = useState(null);
    const [loading, setLoading] = useState(true);

    useEffect(() => {
        const token = localStorage.getItem('rewise_token');
        const name = localStorage.getItem('rewise_name');
        const email = localStorage.getItem('rewise_email');
        if (token && name && email) {
            setUser({ token, name, email });
        }
        setLoading(false);
    }, []);

    const login = async (email, password) => {
        const data = await authApi.login({ email, password });
        localStorage.setItem('rewise_token', data.token);
        localStorage.setItem('rewise_name', data.name);
        localStorage.setItem('rewise_email', data.email);
        setUser({ token: data.token, name: data.name, email: data.email });
        return data;
    };

    const register = async (name, email, password) => {
        const data = await authApi.register({ name, email, password });
        localStorage.setItem('rewise_token', data.token);
        localStorage.setItem('rewise_name', data.name);
        localStorage.setItem('rewise_email', data.email);
        setUser({ token: data.token, name: data.name, email: data.email });
        return data;
    };

    const logout = () => {
        localStorage.removeItem('rewise_token');
        localStorage.removeItem('rewise_name');
        localStorage.removeItem('rewise_email');
        setUser(null);
    };

    return (
        <AuthContext.Provider value={{ user, loading, login, register, logout }}>
            {children}
        </AuthContext.Provider>
    );
}

export function useAuth() {
    const context = useContext(AuthContext);
    if (!context) throw new Error('useAuth must be used within AuthProvider');
    return context;
}
