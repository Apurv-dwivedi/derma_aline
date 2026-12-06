import { useState, useEffect } from 'react';
import { useNavigate, useLocation } from 'react-router-dom';
import { Lock, Mail, AlertCircle, Shield, CheckCircle2, KeyRound, ArrowLeft } from 'lucide-react';
import API from '../services/api';
import PasswordInput from '../components/PasswordInput';
import '../styles/pages.css';

const Login = () => {
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');
  const [loading, setLoading] = useState(false);

  const [forgotMode, setForgotMode] = useState(false);
  const [otpSent, setOtpSent] = useState(false);
  const [otp, setOtp] = useState('');
  const [newPassword, setNewPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');

  const navigate = useNavigate();
  const location = useLocation();
  const isDisabledRedirect = new URLSearchParams(location.search).get('disabled') === '1';
  const [disabledBannerDismissed, setDisabledBannerDismissed] = useState(false);
  const [statusCheckToken, setStatusCheckToken] = useState(() => {
    try {
      return sessionStorage.getItem('disabledStatusToken') || '';
    } catch {
      return '';
    }
  });

  const isOwnerRoute = location.pathname.includes('/owner') || location.pathname.includes('/admin');
  const isStaffRoute = location.pathname.includes('/staff');

  useEffect(() => {
    if (!statusCheckToken) return undefined;

    let cancelled = false;
    const checkReenabledStatus = async () => {
      try {
        const res = await API.post('/auth/account-status', { token: statusCheckToken });
        if (!cancelled && res.data?.enabled) {
          setError('');
          setDisabledBannerDismissed(true);
          setSuccess('Your portal access has been enabled by clinic management. You may sign in now.');
          setStatusCheckToken('');
          try {
            sessionStorage.removeItem('disabledStatusToken');
          } catch {
            // Ignore storage errors
          }
          if (window.location.search.includes('disabled=1')) {
            window.history.replaceState({}, '', location.pathname);
          }
        }
      } catch {
        // Ignore transient or expired status check tokens
      }
    };

    checkReenabledStatus();
    const handleVisibility = () => {
      if (document.visibilityState === 'visible') {
        checkReenabledStatus();
      }
    };
    window.addEventListener('focus', checkReenabledStatus);
    document.addEventListener('visibilitychange', handleVisibility);
    const interval = setInterval(checkReenabledStatus, 4000);

    return () => {
      cancelled = true;
      clearInterval(interval);
      window.removeEventListener('focus', checkReenabledStatus);
      document.removeEventListener('visibilitychange', handleVisibility);
    };
  }, [statusCheckToken, location.pathname]);

  const handleLogin = async (e) => {
    e.preventDefault();
    setLoading(true);
    setError('');

    try {
      const response = await API.post('/auth/login', { 
        email, 
        password, 
        portal: 'internal' 
      });
      const { token, role, fullName } = response.data;

      const upperRole = (role || '').toUpperCase();

      if (upperRole !== 'ADMIN' && upperRole !== 'SUPER_ADMIN' && upperRole !== 'STAFF') {
        setError('Access Denied: Patient accounts cannot access internal staff portals.');
        setLoading(false);
        return;
      }

      if (!token) {
        setError('Authentication failed: missing security token.');
        setLoading(false);
        return;
      }
      localStorage.setItem('token', token);
      localStorage.setItem('role', role);
      localStorage.setItem('fullName', fullName || '');
      localStorage.setItem('email', email);
      try {
        sessionStorage.removeItem('disabledStatusToken');
      } catch {
        // Ignore storage errors
      }
      setStatusCheckToken('');
      setDisabledBannerDismissed(true);

      // Route workers to Staff Workspace, and managers to Full Admin Dashboard
      if (upperRole === 'STAFF') {
        navigate('/staff');
      } else {
        navigate('/admin');
      }
    } catch (err) {
      console.error("Internal login failed:", err);
      setSuccess('');
      setError(err.response?.data?.message || 'Invalid credentials or access restricted.');
      const nextStatusToken = err.response?.data?.statusCheckToken;
      if (nextStatusToken) {
        setStatusCheckToken(nextStatusToken);
        setDisabledBannerDismissed(false);
        try {
          sessionStorage.setItem('disabledStatusToken', nextStatusToken);
        } catch {
          // Ignore storage errors
        }
      }
    } finally {
      setLoading(false);
    }
  };

  const handleRequestInternalOtp = async (e) => {
    if (e && e.preventDefault) e.preventDefault();
    if (!email.trim()) {
      setError('Please enter your registered Staff or Admin email.');
      return;
    }
    setLoading(true);
    setError('');
    setSuccess('');

    try {
      const res = await API.post('/auth/internal-forgot-password', {
        email: email.trim().toLowerCase()
      });
      setOtpSent(true);
      setSuccess(res.data?.message || 'If an authorized clinic account exists, a 6-digit verification code has been sent.');
    } catch (err) {
      setError(err.response?.data?.message || 'Unable to send verification code right now. Please try again.');
    } finally {
      setLoading(false);
    }
  };

  const handleResetInternalPassword = async (e) => {
    e.preventDefault();
    setError('');
    setSuccess('');

    if (!otp || otp.trim().length !== 6) {
      setError('Please enter the 6-digit verification code sent to your email.');
      return;
    }
    if (newPassword.length < 10) {
      setError('New password must be at least 10 characters long.');
      return;
    }
    if (newPassword !== confirmPassword) {
      setError('Passwords do not match.');
      return;
    }

    setLoading(true);
    try {
      const res = await API.post('/auth/internal-reset-password', {
        email: email.trim().toLowerCase(),
        otp: otp.trim(),
        newPassword
      });
      setForgotMode(false);
      setOtpSent(false);
      setOtp('');
      setNewPassword('');
      setConfirmPassword('');
      setPassword('');
      setSuccess(res.data?.message || 'Password updated successfully! Please sign in with your new password.');
    } catch (err) {
      setError(err.response?.data?.message || 'Invalid or expired verification code.');
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="internal-page staff-auth-page-bg">
      <div className="staff-auth-card">
        
        <div style={{ textAlign: 'center', marginBottom: '25px' }}>
          <div style={{
            display: 'inline-flex',
            alignItems: 'center',
            justifyContent: 'center',
            width: '56px',
            height: '56px',
            backgroundColor: '#f5efe6',
            borderRadius: '50%',
            marginBottom: '12px'
          }}>
            <Shield size={28} color="#7c6a5d" />
          </div>
          <h2 style={{ fontSize: '1.5rem', color: '#3a2d24', margin: '0 0 5px 0', fontWeight: '700' }}>
            {isOwnerRoute ? 'Owner Executive Suite' : isStaffRoute ? 'Staff Operations Portal' : 'Clinic Operations Login'}
          </h2>
          <p style={{ color: '#8c7b70', fontSize: '0.88rem', margin: 0 }}>
            {isOwnerRoute 
              ? 'Authorized Master Access for Clinic Management' 
              : isStaffRoute 
              ? 'Dedicated Clinical Workspace for Authorized Staff' 
              : 'Authorized Clinic Access'}
          </p>
        </div>

        {(error || (isDisabledRedirect && !disabledBannerDismissed)) && (
          <div style={{ 
            display: 'flex', 
            alignItems: 'center', 
            gap: '8px', 
            padding: '12px', 
            backgroundColor: '#fef2f2', 
            color: '#991b1b', 
            borderRadius: '8px', 
            marginBottom: '20px', 
            fontSize: '0.88rem',
            lineHeight: '1.4'
          }}>
            <AlertCircle size={18} style={{ flexShrink: 0 }} /> 
            <span>{error || 'Your portal access has been disabled or signed out by clinic management.'}</span>
          </div>
        )}

        {success && (
          <div style={{
            display: 'flex',
            alignItems: 'center',
            gap: '8px',
            padding: '12px',
            backgroundColor: '#f0fdf4',
            color: '#166534',
            border: '1px solid #bbf7d0',
            borderRadius: '8px',
            marginBottom: '20px',
            fontSize: '0.88rem',
            lineHeight: '1.4'
          }}>
            <CheckCircle2 size={18} style={{ flexShrink: 0 }} />
            <span>{success}</span>
          </div>
        )}

        {!forgotMode ? (
        <form onSubmit={handleLogin}>
          <div className="form-group" style={{ marginBottom: '18px' }}>
            <label className="form-label" style={{ display: 'flex', alignItems: 'center', gap: '8px', marginBottom: '8px', fontWeight: '600', fontSize: '0.9rem', color: '#4a3b30' }}>
              <Mail size={16} color="#7c6a5d" /> Staff / Admin Email
            </label>
            <input 
              type="email" 
              className="form-input" 
              placeholder="name@dermaaline.com" 
              value={email} 
              onChange={(e) => setEmail(e.target.value)} 
              required 
              style={{ width: '100%', padding: '12px', borderRadius: '8px', border: '1px solid #d4c5b9', boxSizing: 'border-box' }} 
            />
          </div>

          <div className="form-group" style={{ marginBottom: '20px' }}>
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: '8px', marginBottom: '8px' }}>
              <label className="form-label" style={{ display: 'flex', alignItems: 'center', gap: '8px', margin: 0, fontWeight: '600', fontSize: '0.9rem', color: '#4a3b30' }}>
                <Lock size={16} color="#7c6a5d" /> Password
              </label>
              <button
                type="button"
                onClick={() => {
                  setForgotMode(true);
                  setOtpSent(false);
                  setError('');
                  setSuccess('');
                }}
                style={{
                  background: 'none',
                  border: 'none',
                  padding: 0,
                  fontSize: '0.82rem',
                  color: '#7c6a5d',
                  fontWeight: '600',
                  cursor: 'pointer',
                  whiteSpace: 'nowrap'
                }}
              >
                Forgot Password?
              </button>
            </div>
            <PasswordInput
              className="form-input"
              placeholder="••••••••••••"
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              required
              iconColor="#7c6a5d"
              style={{ width: '100%', padding: '12px', borderRadius: '8px', border: '1px solid #d4c5b9' }}
            />
          </div>

          <button 
            type="submit" 
            className="btn-primary" 
            disabled={loading} 
            style={{ 
              width: '100%', 
              padding: '13px', 
              fontSize: '1rem', 
              fontWeight: '700',
              cursor: loading ? 'not-allowed' : 'pointer'
            }}
          >
            {loading ? 'Authenticating...' : 'Sign In to Workspace'}
          </button>
        </form>
        ) : !otpSent ? (
        <form onSubmit={handleRequestInternalOtp}>
          <div className="form-group" style={{ marginBottom: '18px' }}>
            <label className="form-label" style={{ display: 'flex', alignItems: 'center', gap: '8px', marginBottom: '8px', fontWeight: '600', fontSize: '0.9rem', color: '#4a3b30' }}>
              <Mail size={16} color="#7c6a5d" /> Staff / Admin Email
            </label>
            <input
              type="email"
              className="form-input"
              placeholder="name@dermaaline.com"
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              required
              style={{ width: '100%', padding: '12px', borderRadius: '8px', border: '1px solid #d4c5b9', boxSizing: 'border-box' }}
            />
          </div>
          <button
            type="submit"
            className="btn-primary"
            disabled={loading}
            style={{ width: '100%', padding: '13px', fontSize: '1rem', fontWeight: '700', cursor: loading ? 'not-allowed' : 'pointer', marginBottom: '12px' }}
          >
            {loading ? 'Sending Verification OTP...' : 'Send 6-Digit Reset Code'}
          </button>
          <button
            type="button"
            onClick={() => { setForgotMode(false); setError(''); setSuccess(''); }}
            style={{ width: '100%', background: 'none', border: '1px solid #d4c5b9', borderRadius: '8px', padding: '10px', color: '#5a4638', fontWeight: '600', cursor: 'pointer', display: 'flex', alignItems: 'center', justifyContent: 'center', gap: '6px' }}
          >
            <ArrowLeft size={16} /> Back to Sign In
          </button>
        </form>
        ) : (
        <form onSubmit={handleResetInternalPassword}>
          <div className="form-group" style={{ marginBottom: '14px' }}>
            <label className="form-label" style={{ display: 'flex', alignItems: 'center', gap: '8px', marginBottom: '6px', fontWeight: '600', fontSize: '0.88rem', color: '#4a3b30' }}>
              <KeyRound size={15} color="#7c6a5d" /> 6-Digit Email OTP
            </label>
            <input
              type="text"
              inputMode="numeric"
              maxLength={6}
              className="form-input"
              placeholder="Enter 6-digit code"
              value={otp}
              onChange={(e) => setOtp(e.target.value.replace(/\D/g, '').slice(0, 6))}
              required
              style={{ width: '100%', padding: '12px', borderRadius: '8px', border: '1px solid #d4c5b9', boxSizing: 'border-box', letterSpacing: '0.2em', textAlign: 'center', fontWeight: '700' }}
            />
          </div>
          <div className="form-group" style={{ marginBottom: '14px' }}>
            <label className="form-label" style={{ display: 'flex', alignItems: 'center', gap: '8px', marginBottom: '6px', fontWeight: '600', fontSize: '0.88rem', color: '#4a3b30' }}>
              <Lock size={15} color="#7c6a5d" /> New Password (10+ characters)
            </label>
            <PasswordInput
              className="form-input"
              placeholder="At least 10 characters"
              value={newPassword}
              onChange={(e) => setNewPassword(e.target.value)}
              required
              iconColor="#7c6a5d"
              style={{ width: '100%', padding: '12px', borderRadius: '8px', border: '1px solid #d4c5b9' }}
            />
          </div>
          <div className="form-group" style={{ marginBottom: '18px' }}>
            <label className="form-label" style={{ display: 'flex', alignItems: 'center', gap: '8px', marginBottom: '6px', fontWeight: '600', fontSize: '0.88rem', color: '#4a3b30' }}>
              <Lock size={15} color="#7c6a5d" /> Confirm New Password
            </label>
            <PasswordInput
              className="form-input"
              placeholder="Re-enter new password"
              value={confirmPassword}
              onChange={(e) => setConfirmPassword(e.target.value)}
              required
              iconColor="#7c6a5d"
              style={{ width: '100%', padding: '12px', borderRadius: '8px', border: '1px solid #d4c5b9' }}
            />
          </div>
          <button
            type="submit"
            className="btn-primary"
            disabled={loading}
            style={{ width: '100%', padding: '13px', fontSize: '1rem', fontWeight: '700', cursor: loading ? 'not-allowed' : 'pointer', marginBottom: '10px' }}
          >
            {loading ? 'Updating Password...' : 'Reset Password'}
          </button>
          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: '10px', marginTop: '6px' }}>
            <button
              type="button"
              onClick={handleRequestInternalOtp}
              disabled={loading}
              style={{ background: 'none', border: 'none', padding: 0, color: '#7c6a5d', fontSize: '0.82rem', fontWeight: '600', cursor: 'pointer' }}
            >
              Resend Code
            </button>
            <button
              type="button"
              onClick={() => { setForgotMode(false); setOtpSent(false); setError(''); setSuccess(''); }}
              style={{ background: 'none', border: 'none', padding: 0, color: '#5a4638', fontSize: '0.82rem', fontWeight: '600', cursor: 'pointer' }}
            >
              Back to Sign In
            </button>
          </div>
        </form>
        )}

        <div style={{ textAlign: 'center', marginTop: '22px', borderTop: '1px solid #f0eae1', paddingTop: '15px' }}>
          <p style={{ fontSize: '0.82rem', color: '#a39284', margin: 0 }}>
            Public patient? <a href="/auth" style={{ color: '#7c6a5d', fontWeight: '600', textDecoration: 'none' }}>Go to Patient Login</a>
          </p>
        </div>
      </div>
    </div>
  );
};

export default Login;
