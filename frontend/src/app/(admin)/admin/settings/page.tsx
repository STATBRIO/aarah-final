'use client';

import { API_URL } from '@/lib/api';
import { getClientAuthHeaders } from '@/lib/integrationAdapters';
import { useAdminAuth } from '@/hooks/useAdminAuth';
import type { AdminUser } from '@/types';

type AuthUser = AdminUser;

import { useState, useEffect, useCallback, useRef } from 'react';
import {
    User, Store, Save, CheckCircle2, AlertCircle, X,
    RefreshCw, LogOut, Shield
} from 'lucide-react';

// ─── Types ────────────────────────────────────────────────────────────────────

/** Shape of `data` from GET /api/admin/profile (API DTO). */
type AdminProfileApiPayload = {
    id?: number;
    name?: string | null;
    email?: string | null;
    phoneNumber?: string | null;
};

/** Personal Information form (UI view model; not the raw API shape). */
type ProfileFormViewModel = {
    firstName: string;
    lastName: string;
    email: string;
    phoneNumber: string;
};

/**
 * Maps admin profile API payload → form state (separates full `name` into first/last).
 */
function mapProfileResponseToViewModel(payload: AdminProfileApiPayload | null | undefined): ProfileFormViewModel {
    if (!payload) {
        return { firstName: '', lastName: '', email: '', phoneNumber: '' };
    }
    const fullName = payload.name || '';
    const nameParts = fullName.trim().split(/\s+/).filter(Boolean);
    const firstName = nameParts[0] || '';
    const lastName = nameParts.slice(1).join(' ') || '';
    return {
        firstName,
        lastName,
        email: payload.email || '',
        phoneNumber: payload.phoneNumber || '',
    };
}

// ─── Toast System ─────────────────────────────────────────────────────────────
interface ToastItem { id: string; type: 'success' | 'error'; message: string }
function useToast() {
    const [items, setItems] = useState<ToastItem[]>([]);
    const uidRef = useRef(0);
    const add = useCallback((type: ToastItem['type'], message: string) => {
        const id = String(++uidRef.current);
        setItems(p => [...p.slice(-4), { id, type, message }]);
        setTimeout(() => setItems(p => p.filter(t => t.id !== id)), 3800);
    }, []);
    const remove = useCallback((id: string) => setItems(p => p.filter(t => t.id !== id)), []);
    return { items, toast: { success: (m: string) => add('success', m), error: (m: string) => add('error', m) }, remove };
}

function ToastContainer({ items, remove }: { items: ToastItem[]; remove: (id: string) => void }) {
    return (
        <div className="fixed top-6 right-6 z-[600] flex flex-col gap-2 pointer-events-none">
            {items.map(t => (
                <div key={t.id} className="flex items-center gap-4 px-4 py-4 rounded-xl pointer-events-auto"
                    style={{ background: t.type === 'success' ? 'rgba(34,197,94,0.13)' : 'rgba(239,68,68,0.13)', border: `1px solid ${t.type === 'success' ? 'rgba(34,197,94,0.28)' : 'rgba(239,68,68,0.28)'}`, color: t.type === 'success' ? '#4ade80' : '#f87171', backdropFilter: 'blur(20px)', boxShadow: '0 8px 32px rgba(0,0,0,0.5)', animation: 'fadeUp 250ms ease forwards' }}>
                    {t.type === 'success' ? <CheckCircle2 className="w-4 h-4 shrink-0" /> : <AlertCircle className="w-4 h-4 shrink-0" />}
                    <span className="text-[12px] font-medium">{t.message}</span>
                    <button onClick={() => remove(t.id)} className="ml-2 opacity-50 hover:opacity-100"><X className="w-3.5 h-3.5" /></button>
                </div>
            ))}
        </div>
    );
}

// ─── UI Components ────────────────────────────────────────────────────────────
function FieldLabel({ children }: { children: React.ReactNode }) {
    return <label className="text-white/40 text-[10px] uppercase tracking-widest font-semibold block mb-2.5">{children}</label>;
}

function TextInput({ value, onChange, placeholder, disabled, type = 'text' }: any) {
    return (
        <input type={type} value={value ?? ''} onChange={e => onChange(e.target.value)} placeholder={placeholder} disabled={disabled}
            className={`w-full px-4 py-2 rounded-xl text-[12px] text-white outline-none border border-white/[0.09] transition-colors focus:border-white/20 ${disabled ? 'opacity-40 cursor-not-allowed' : ''}`}
            style={{ background: 'rgba(255,255,255,0.04)' }} />
    );
}

// ─── Sections ─────────────────────────────────────────────────────────────────

// 1. Profile Settings (Available to ALL)
function ProfileSection({ currentUser, toast }: { currentUser: AuthUser, toast: any }) {
    const [form, setForm] = useState<ProfileFormViewModel>({ firstName: '', lastName: '', email: '', phoneNumber: '' });
    const [pwForm, setPwForm] = useState({ currentPassword: '', newPassword: '' });
    const [loading, setLoading] = useState(true);
    const [saving, setSaving] = useState(false);

    useEffect(() => {
        let cancelled = false;
        setLoading(true);
        (async () => {
            try {
                const res = await fetch(`${API_URL}/api/admin/profile`, { headers: getClientAuthHeaders() });
                if (res.status === 401) {
                    window.location.href = '/admin/login';
                    return;
                }
                if (!res.ok) throw new Error('Failed to load profile');
                const json = await res.json();
                const payload = json?.data as AdminProfileApiPayload | undefined;
                if (!cancelled) {
                    setForm(mapProfileResponseToViewModel(payload));
                }
            } catch {
                if (!cancelled) {
                    setForm({ firstName: '', lastName: '', email: '', phoneNumber: '' });
                }
            } finally {
                if (!cancelled) setLoading(false);
            }
        })();
        return () => { cancelled = true; };
    }, [currentUser.id]);

    const handleSaveProfile = async () => {
        setSaving(true);
        try {
            const name = [form.firstName, form.lastName].filter(Boolean).join(' ').trim();
            const res = await fetch(`${API_URL}/api/admin/profile`, {
                method: 'PATCH',
                headers: getClientAuthHeaders({ 'Content-Type': 'application/json' }),
                body: JSON.stringify({ name, email: form.email }),
            });
            if (res.ok) {
                toast.success('Profile updated.');
                setTimeout(() => window.location.reload(), 800); // Reload to reflect changes in Header
            } else throw new Error();
        } catch { toast.error('Failed to update profile.'); }
        setSaving(false);
    };

    const handleSavePassword = async () => {
        if (!pwForm.currentPassword || pwForm.newPassword.length < 8) { toast.error('New password must be at least 8 chars.'); return; }
        setSaving(true);
        try {
            const res = await fetch(`${API_URL}/api/admin/profile/password`, {
        method: 'POST', headers: getClientAuthHeaders({ 'Content-Type': 'application/json' }), body: JSON.stringify({ ...pwForm }) });
            if (res.ok) { toast.success('Password changed.'); setPwForm({ currentPassword: '', newPassword: '' }); } else throw new Error();
        } catch { toast.error('Failed to change password. Check current password.'); }
        setSaving(false);
    };

    if (loading) return <div className="animate-pulse h-64 bg-white/5 rounded-2xl" />;

    return (
        <div className="space-y-8">
            <div className="p-6 rounded-2xl border border-white/[0.05] bg-white/[0.02]">
                <h3 className="text-white font-semibold text-[15px] mb-6">Personal Information</h3>
                <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
                    <div><FieldLabel>First Name</FieldLabel><TextInput value={form.firstName || ''} onChange={(v: string) => setForm({ ...form, firstName: v })} /></div>
                    <div><FieldLabel>Last Name</FieldLabel><TextInput value={form.lastName || ''} onChange={(v: string) => setForm({ ...form, lastName: v })} /></div>
                    <div className="md:col-span-2"><FieldLabel>Email (Read Only)</FieldLabel><TextInput value={form.email || ''} disabled /></div>
                    <div className="md:col-span-2"><FieldLabel>Phone (Read Only)</FieldLabel><TextInput value={form.phoneNumber || ''} disabled /></div>
                </div>
                <button onClick={handleSaveProfile} disabled={saving} className="mt-6 flex items-center gap-2 px-6 py-2 rounded-xl text-[12px] font-bold text-black bg-white hover:bg-white/90 disabled:opacity-50 transition-all">
                    {saving ? <RefreshCw className="w-4 h-4 animate-spin" /> : <Save className="w-4 h-4" />} Save Profile
                </button>
            </div>

            <div className="p-6 rounded-2xl border border-white/[0.05] bg-white/[0.02]">
                <h3 className="text-white font-semibold text-[15px] mb-6">Change Password</h3>
                <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
                    <div><FieldLabel>Current Password</FieldLabel><TextInput type="password" value={pwForm.currentPassword} onChange={(v: string) => setPwForm({ ...pwForm, currentPassword: v })} /></div>
                    <div><FieldLabel>New Password</FieldLabel><TextInput type="password" value={pwForm.newPassword} onChange={(v: string) => setPwForm({ ...pwForm, newPassword: v })} /></div>
                </div>
                <button onClick={handleSavePassword} disabled={saving || !pwForm.currentPassword || !pwForm.newPassword} className="mt-6 flex items-center gap-2 px-6 py-2 rounded-xl text-[12px] font-bold text-black bg-white hover:bg-white/90 disabled:opacity-50 transition-all">
                    {saving ? <RefreshCw className="w-4 h-4 animate-spin" /> : <Shield className="w-4 h-4" />} Update Password
                </button>
            </div>
        </div>
    );
}

// 2. Store Settings
function StoreSection({ toast }: { toast: any }) {
    const [form, setForm] = useState({ 
        storeName: '', 
        currency: 'INR', 
        supportEmail: '', 
        phone: '', 
        address: '', 
        instagram: '', 
        facebook: '', 
        youtube: '',
        storyTitle: '',
        storyDescription: '',
        storyImageUrl: '',
        storyKicker: '',
        quoteText: '',
        quoteAuthor: ''
    });
    const [loading, setLoading] = useState(true);
    const [saving, setSaving] = useState(false);

    const loadSettings = useCallback(async () => {
        setLoading(true);
        try {
            const res = await fetch(`${API_URL}/api/admin/settings`, { headers: getClientAuthHeaders() });
            if (res.ok) {
                const raw = await res.json();
                const payload = raw?.data ?? raw;
                const data = payload?.settings || payload;
                setForm({
                    storeName: data.storeName || '',
                    supportEmail: data.email || '',
                    phone: data.phone || '',
                    address: data.address || '',
                    currency: data.currency || 'INR',
                    instagram: data.instagram || data.instagramUrl || '',
                    facebook: data.facebook || '',
                    youtube: data.youtube || '',
                    storyTitle: data.storyTitle || '',
                    storyDescription: data.storyDescription || '',
                    storyImageUrl: data.storyImageUrl || '',
                    storyKicker: data.storyKicker || '',
                    quoteText: data.quoteText || '',
                    quoteAuthor: data.quoteAuthor || ''
                });
            }
        } catch {
            toast.error('Failed to load store settings.');
        } finally {
            setLoading(false);
        }
    }, [toast]);

    useEffect(() => {
        loadSettings();
    }, [loadSettings]);

    const handleSave = async () => {
        setSaving(true);
        try {
            const payload = {
                storeName: form.storeName,
                currency: form.currency,
                email: form.supportEmail,
                phone: form.phone,
                address: form.address,
                instagram: form.instagram,
                facebook: form.facebook,
                youtube: form.youtube,
                storyTitle: form.storyTitle,
                storyDescription: form.storyDescription,
                storyImageUrl: form.storyImageUrl,
                storyKicker: form.storyKicker,
                quoteText: form.quoteText,
                quoteAuthor: form.quoteAuthor
            };
            const res = await fetch(`${API_URL}/api/admin/settings`, {
                method: 'PATCH', 
                headers: getClientAuthHeaders({ 'Content-Type': 'application/json' }), 
                body: JSON.stringify(payload) 
            });
            if (res.ok) {
                toast.success('Store details updated.');
                await loadSettings(); // Refetch to confirm
            } else {
                throw new Error();
            }
        } catch { 
            toast.error('Failed to update store.'); 
        } finally {
            setSaving(false);
        }
    };

    if (loading) return <div className="animate-pulse h-64 bg-white/5 rounded-2xl" />;

    return (
        <div className="p-6 rounded-2xl border border-white/[0.05] bg-white/[0.02]">
            <div className="flex items-center justify-between mb-6">
                <h3 className="text-white font-semibold text-[15px]">Store Configuration</h3>
                <button 
                    onClick={loadSettings} 
                    disabled={loading || saving} 
                    className="flex items-center gap-2.5 px-4 py-2.5 rounded-lg border border-white/[0.1] text-[11px] font-sans font-bold tracking-widest uppercase text-white/50 hover:bg-white/5 hover:text-white transition-all disabled:opacity-50"
                    title="Refresh Settings"
                >
                    <RefreshCw className={`w-3.5 h-3.5 ${loading ? 'animate-spin' : ''}`} /> Refresh
                </button>
            </div>
            <div className="grid grid-cols-1 md:grid-cols-2 gap-6 mb-8">
                <div><FieldLabel>Store Name</FieldLabel><TextInput value={form.storeName} onChange={(v: string) => setForm({ ...form, storeName: v })} /></div>
                <div><FieldLabel>Currency</FieldLabel><TextInput value={form.currency} onChange={(v: string) => setForm({ ...form, currency: v })} /></div>
                <div><FieldLabel>Support Email</FieldLabel><TextInput type="email" value={form.supportEmail} onChange={(v: string) => setForm({ ...form, supportEmail: v })} /></div>
                <div><FieldLabel>Support Phone</FieldLabel><TextInput value={form.phone} onChange={(v: string) => setForm({ ...form, phone: v })} /></div>
                <div className="md:col-span-2"><FieldLabel>Physical Address</FieldLabel><TextInput value={form.address} onChange={(v: string) => setForm({ ...form, address: v })} /></div>
            </div>

            <h3 className="text-white font-semibold text-[15px] mb-6 pt-6 border-t border-white/[0.05]">Social Links</h3>
            <div className="grid grid-cols-1 md:grid-cols-3 gap-6 mb-8">
                <div><FieldLabel>Instagram Username/URL</FieldLabel><TextInput value={form.instagram} onChange={(v: string) => setForm({ ...form, instagram: v })} placeholder="e.g. aarah.maternity" /></div>
                <div><FieldLabel>Facebook URL</FieldLabel><TextInput value={form.facebook} onChange={(v: string) => setForm({ ...form, facebook: v })} placeholder="https://facebook.com/..." /></div>
                <div><FieldLabel>YouTube URL</FieldLabel><TextInput value={form.youtube} onChange={(v: string) => setForm({ ...form, youtube: v })} placeholder="https://youtube.com/..." /></div>
            </div>

            <h3 className="text-white font-semibold text-[15px] mb-6 pt-6 border-t border-white/[0.05]">Brand Story & Content</h3>
            <div className="grid grid-cols-1 md:grid-cols-2 gap-6 mb-6">
                <div><FieldLabel>Story Kicker</FieldLabel><TextInput value={form.storyKicker} onChange={(v: string) => setForm({ ...form, storyKicker: v })} placeholder="e.g. OUR STORY" /></div>
                <div><FieldLabel>Story Title</FieldLabel><TextInput value={form.storyTitle} onChange={(v: string) => setForm({ ...form, storyTitle: v })} /></div>
                <div className="md:col-span-2"><FieldLabel>Story Description</FieldLabel><TextInput value={form.storyDescription} onChange={(v: string) => setForm({ ...form, storyDescription: v })} /></div>
                <div className="md:col-span-2"><FieldLabel>Story Image URL</FieldLabel><TextInput value={form.storyImageUrl} onChange={(v: string) => setForm({ ...form, storyImageUrl: v })} /></div>
            </div>

            <h3 className="text-white font-semibold text-[15px] mb-6 pt-6 border-t border-white/[0.05]">Quote Section</h3>
            <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
                <div className="md:col-span-2"><FieldLabel>Quote Text</FieldLabel><TextInput value={form.quoteText} onChange={(v: string) => setForm({ ...form, quoteText: v })} /></div>
                <div><FieldLabel>Quote Author</FieldLabel><TextInput value={form.quoteAuthor} onChange={(v: string) => setForm({ ...form, quoteAuthor: v })} /></div>
            </div>

            <button onClick={handleSave} disabled={saving} className="mt-8 flex items-center gap-2 px-6 py-2 rounded-xl text-[12px] font-bold text-black bg-white hover:bg-white/90 disabled:opacity-50 transition-all">
                {saving ? <RefreshCw className="w-4 h-4 animate-spin" /> : <Save className="w-4 h-4" />} Save Store Settings
            </button>
        </div>
    );
}

// ─── Main Page ────────────────────────────────────────────────────────────────
export default function AdminSettingsPage() {
    const { items: toastItems, toast, remove: removeToast } = useToast();
    const { currentUser, isMounted, handleLogout } = useAdminAuth();
    const [activeTab, setActiveTab] = useState<'profile' | 'store'>('profile');

    if (!isMounted || !currentUser) return (
        <div className="min-h-screen flex items-center justify-center" style={{ background: '#0e0e0e' }}>
            <div className="w-8 h-8 border-2 border-white/20 border-t-white rounded-full animate-spin" />
        </div>
    );

    return (
        <div className="min-h-screen flex flex-col" style={{ background: '#0e0e0e', fontFamily: "'DM Sans',sans-serif", color: '#fff' }}>

            {/* Header */}
            <div className="sticky top-0 z-40 border-b border-white/[0.07] bg-[#0e0e0e]/90 backdrop-blur-md px-6 md:px-10 py-6 flex items-center justify-between">
                <div>
                    <h1 className="text-white font-bold text-[20px]" style={{ fontFamily: "'Georgia',serif" }}>System Settings</h1>
                    <p className="text-white/40 text-[12px] mt-0.5">Manage your account and preferences</p>
                </div>
                <button onClick={handleLogout} className="flex items-center gap-2 px-4 py-2 rounded-xl text-[12px] font-semibold text-white/50 border border-white/[0.1] hover:text-white hover:bg-white/5 transition-colors">
                    <LogOut className="w-3.5 h-3.5" /> Sign Out
                </button>
            </div>

            {/* Layout */}
            <div className="flex-1 flex flex-col md:flex-row max-w-6xl mx-auto w-full px-6 md:px-10 py-8 gap-8">

                {/* Navigation Sidebar */}
                <nav className="w-full md:w-64 shrink-0 flex flex-row md:flex-col gap-2 overflow-x-auto md:overflow-visible no-scrollbar">
                    <button onClick={() => setActiveTab('profile')} className={`flex items-center gap-4 px-4 py-4 rounded-xl text-[13px] font-medium transition-colors ${activeTab === 'profile' ? 'bg-white/10 text-white' : 'text-white/40 hover:text-white hover:bg-white/5'}`}>
                        <User className="w-4 h-4" /> Personal Profile
                    </button>
                    <button onClick={() => setActiveTab('store')} className={`flex items-center gap-4 px-4 py-4 rounded-xl text-[13px] font-medium transition-colors ${activeTab === 'store' ? 'bg-white/10 text-white' : 'text-white/40 hover:text-white hover:bg-white/5'}`}>
                        <Store className="w-4 h-4" /> Store Config
                    </button>
                </nav>

                {/* Main Content Area */}
                <div className="flex-1 min-w-0">
                    {activeTab === 'profile' && <ProfileSection currentUser={currentUser} toast={toast} />}
                    {activeTab === 'store' && <StoreSection toast={toast} />}
                </div>
            </div>

            <ToastContainer items={toastItems} remove={removeToast} />
        </div>
    );
}