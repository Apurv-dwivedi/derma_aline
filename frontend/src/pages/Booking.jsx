import { useState, useEffect } from 'react';
import { useSearchParams } from 'react-router-dom';
import { Calendar as CalendarIcon } from 'lucide-react';
import API from '../services/api';
import { TREATMENTS_DATA } from '../data/treatmentsData';
import { getTodayLocalDateString } from '../utils/authSession';
import '../styles/pages.css';

const Booking = () => {
  const [searchParams] = useSearchParams();
  const requestedTreatment = searchParams.get('treatment') || '';
  const [lastRequestedTreatment, setLastRequestedTreatment] = useState(requestedTreatment);

  const [treatments, setTreatments] = useState([]);
  const [formData, setFormData] = useState({
    patientName: localStorage.getItem('fullName') || '',
    email: localStorage.getItem('email') || '',
    phone: '',
    treatmentName: requestedTreatment,
    appointmentDate: '',
    appointmentTime: '10:00 AM',
    notes: '',
    consent: false, // Data protection consent requirement
    website: '' // Bot honeypot field
  });

  const [slotAvailability, setSlotAvailability] = useState(null);
  const [status, setStatus] = useState({ type: '', message: '' });
  const [loading, setLoading] = useState(false);
  const [otpStep, setOtpStep] = useState(false);
  const [guestOtp, setGuestOtp] = useState('');
  const [otpCooldown, setOtpCooldown] = useState(0);

  useEffect(() => {
    if (otpCooldown <= 0) return;
    const timer = setInterval(() => {
      setOtpCooldown((prev) => (prev > 0 ? prev - 1 : 0));
    }, 1000);
    return () => clearInterval(timer);
  }, [otpCooldown]);

  const timeSlots = [
    "10:00 AM", "11:00 AM", "12:00 PM", "01:30 PM", "03:00 PM", "04:30 PM", "05:30 PM", "06:30 PM"
  ];

  if (requestedTreatment !== lastRequestedTreatment) {
    setLastRequestedTreatment(requestedTreatment);
    if (requestedTreatment) {
      setFormData((prev) => ({ ...prev, treatmentName: requestedTreatment }));
    }
  }

  useEffect(() => {
    // Fetch dynamic treatments from the database, falling back to verified clinic menu if none returned
    const fetchTreatments = async () => {
      try {
        const res = await API.get('/treatments/active');
        const dbList = Array.isArray(res.data) ? res.data : [];
        let options = dbList.length > 0
          ? dbList
          : TREATMENTS_DATA.map((t) => ({ id: t.id, name: t.name }));
        if (
          requestedTreatment &&
          !options.some((opt) => opt.name?.toLowerCase() === requestedTreatment.toLowerCase())
        ) {
          options = [{ id: 'requested-treatment', name: requestedTreatment }, ...options];
        }
        setTreatments(options);
        if (options.length > 0) {
          setFormData((prev) => ({ ...prev, treatmentName: prev.treatmentName || options[0].name }));
        }
      } catch (err) {
        console.error("Failed to load treatments:", err);
        let fallback = TREATMENTS_DATA.map((t) => ({ id: t.id, name: t.name }));
        if (
          requestedTreatment &&
          !fallback.some((opt) => opt.name?.toLowerCase() === requestedTreatment.toLowerCase())
        ) {
          fallback = [{ id: 'requested-treatment', name: requestedTreatment }, ...fallback];
        }
        setTreatments(fallback);
        if (fallback.length > 0) {
          setFormData((prev) => ({ ...prev, treatmentName: prev.treatmentName || fallback[0].name }));
        }
      }
    };
    fetchTreatments();
  }, [requestedTreatment]);

  useEffect(() => {
    if (!formData.appointmentDate) {
      return;
    }
    let cancelled = false;
    API.get('/appointments/availability', {
      params: {
        date: formData.appointmentDate,
        treatmentName: formData.treatmentName || undefined
      }
    })
      .then((res) => {
        if (!cancelled && res.data?.slots) {
          setSlotAvailability(res.data.slots);
        }
      })
      .catch(() => {
        if (!cancelled) setSlotAvailability(null);
      });
    return () => { cancelled = true; };
  }, [formData.appointmentDate, formData.treatmentName]);

  const handleInputChange = (e) => {
    const value = e.target.type === 'checkbox' ? e.target.checked : e.target.value;
    setFormData({ ...formData, [e.target.name]: value });
  };

  const handleRequestOtp = async () => {
    setLoading(true);
    setStatus({ type: '', message: '' });
    try {
      const res = await API.post('/appointments/request-otp', {
        email: formData.email,
        patientName: formData.patientName,
        website: formData.website
      });
      setOtpStep(true);
      setOtpCooldown(60);
      setStatus({
        type: 'success',
        message: res.data?.message || `A 6-digit verification code has been sent to ${formData.email.trim()}.`
      });
    } catch (error) {
      const errMsg = error.response?.data?.message || 'Unable to send verification code right now.';
      setStatus({ type: 'error', message: typeof errMsg === 'string' ? errMsg : 'Unable to send verification code.' });
    } finally {
      setLoading(false);
    }
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    if (!formData.consent) {
      setStatus({ type: 'error', message: 'You must agree to the privacy policy to book an appointment.' });
      return;
    }

    const sessionToken = localStorage.getItem('token');
    const sessionEmail = (localStorage.getItem('email') || '').trim().toLowerCase();
    const isMatchingSignedInEmail = Boolean(
      sessionToken && sessionEmail && sessionEmail === formData.email.trim().toLowerCase()
    );

    if (!isMatchingSignedInEmail && !otpStep) {
      await handleRequestOtp();
      return;
    }

    if (otpStep && !/^\d{6}$/.test(guestOtp.trim())) {
      setStatus({ type: 'error', message: 'Please enter the valid 6-digit verification code sent to your email.' });
      return;
    }

    setLoading(true);
    setStatus({ type: '', message: '' });

    try {
      const payload = {
        patientName: formData.patientName,
        email: formData.email,
        phone: formData.phone,
        treatmentName: formData.treatmentName,
        appointmentDate: formData.appointmentDate,
        appointmentTime: formData.appointmentTime,
        notes: formData.notes,
        website: formData.website,
        ...(otpStep ? { otp: guestOtp.trim() } : {})
      };
      const res = await API.post('/appointments', payload);

      setStatus({ type: 'success', message: res.data?.message || 'Booking confirmed! We will contact you shortly.' });
      setSlotAvailability(null);
      setOtpStep(false);
      setGuestOtp('');
      setOtpCooldown(0);
      setFormData({ ...formData, appointmentDate: '', appointmentTime: '10:00 AM', notes: '', consent: false });
    } catch (error) {
      const errData = error.response?.data;
      if (errData?.requiresOtp && !otpStep) {
        await handleRequestOtp();
        return;
      }
      const errMsg = errData?.message || errData || 'Failed to book appointment. Please check your details.';
      setStatus({ type: 'error', message: typeof errMsg === 'string' ? errMsg : 'Failed to book appointment. Please try again later.' });
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="internal-page booking-page-bg">
      <div className="page-header booking-header-card">
        <h1>Book Your Consultation</h1>
        <p style={{ marginTop: '8px' }}>
          Schedule a personalized skin assessment with our dermatology team.
        </p>
      </div>

      <div className="booking-form-card">
        
        {status.message && (
          <div style={{ padding: '15px', marginBottom: '22px', borderRadius: '8px', backgroundColor: status.type === 'success' ? '#d4edda' : '#f8d7da', color: status.type === 'success' ? '#155724' : '#721c24', fontWeight: '600', textAlign: 'center' }}>
            {status.message}
          </div>
        )}

        <form onSubmit={handleSubmit}>
          <div style={{ position: 'absolute', left: '-9999px', width: '1px', height: '1px', overflow: 'hidden' }} aria-hidden="true">
            <label htmlFor="booking-website">Website</label>
            <input id="booking-website" type="text" name="website" value={formData.website} onChange={handleInputChange} tabIndex={-1} autoComplete="off" />
          </div>
          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(min(100%, 220px), 1fr))', gap: '16px', marginBottom: '18px' }}>
            <div className="form-group">
              <label className="form-label booking-field-label">Full Name</label>
              <input type="text" name="patientName" value={formData.patientName} onChange={handleInputChange} className="form-input booking-field-input" placeholder="Your full name" required />
            </div>
            <div className="form-group">
              <label className="form-label booking-field-label">Phone Number</label>
              <input type="tel" name="phone" value={formData.phone} onChange={handleInputChange} className="form-input booking-field-input" placeholder="+91 98765 43210" required />
            </div>
          </div>

          <div className="form-group" style={{ marginBottom: '18px' }}>
            <label className="form-label booking-field-label">Email Address</label>
            <input type="email" name="email" value={formData.email} onChange={handleInputChange} className="form-input booking-field-input" placeholder="you@example.com" required readOnly={otpStep} />
          </div>

          <div className="form-group" style={{ marginBottom: '18px' }}>
            <label className="form-label booking-field-label">Select Treatment</label>
            <select name="treatmentName" value={formData.treatmentName} onChange={handleInputChange} className="form-input booking-field-input" required>
              {treatments.length === 0 ? <option value="">Loading treatments...</option> : null}
              {treatments.map((t) => <option key={t.id} value={t.name}>{t.name}</option>)}
            </select>
          </div>

          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(min(100%, 220px), 1fr))', gap: '16px', marginBottom: '18px' }}>
            <div className="form-group">
              <label className="form-label booking-field-label">Preferred Date</label>
              <input type="date" name="appointmentDate" value={formData.appointmentDate} onChange={handleInputChange} className="form-input booking-field-input" required min={getTodayLocalDateString()} />
            </div>
            <div className="form-group">
              <label className="form-label booking-field-label">Preferred Time</label>
              <select name="appointmentTime" value={formData.appointmentTime} onChange={handleInputChange} className="form-input booking-field-input">
                {timeSlots.map((time) => {
                  const isAvailable = slotAvailability ? slotAvailability[time] !== false : true;
                  return (
                    <option key={time} value={time} disabled={!isAvailable}>
                      {time}{!isAvailable ? ' (Unavailable)' : ''}
                    </option>
                  );
                })}
              </select>
            </div>
          </div>

          <div className="form-group" style={{ marginBottom: '18px' }}>
            <label className="form-label booking-field-label">Optional Notes</label>
            <textarea name="notes" value={formData.notes} onChange={handleInputChange} className="form-input booking-field-input" rows="3" placeholder="Any specific skin concerns?"></textarea>
          </div>

          {/* Privacy & Data Consent Checkbox */}
          <div className="booking-consent-box">
            <input type="checkbox" name="consent" checked={formData.consent} onChange={handleInputChange} id="consent-checkbox" style={{ marginTop: '3px', width: '17px', height: '17px', cursor: 'pointer', flexShrink: 0 }} />
            <label htmlFor="consent-checkbox" style={{ fontSize: '0.86rem', color: '#5a4638', cursor: 'pointer', lineHeight: '1.45' }}>
              I consent to Derma Aline collecting and securely storing my provided medical details and contact information in accordance with the <a href="/privacy" target="_blank" style={{ color: '#2b7bb9', fontWeight: '600', textDecoration: 'underline' }}>Privacy Policy</a>.
            </label>
          </div>

          {otpStep && (
            <div style={{ backgroundColor: '#FAF7F2', border: '1px solid #d9c5b4', borderRadius: '10px', padding: '16px', marginBottom: '18px' }}>
              <label htmlFor="guest-booking-otp" className="form-label booking-field-label" style={{ display: 'block', marginBottom: '6px' }}>
                Email Verification Code (6-Digit OTP)
              </label>
              <p style={{ fontSize: '0.82rem', color: '#6b5748', marginBottom: '10px', marginTop: 0 }}>
                Enter the 6-digit code sent to <strong>{formData.email}</strong> to verify ownership before confirming your slot.
              </p>
              <input
                id="guest-booking-otp"
                type="text"
                inputMode="numeric"
                maxLength={6}
                value={guestOtp}
                onChange={(e) => setGuestOtp(e.target.value.replace(/\D/g, '').slice(0, 6))}
                className="form-input booking-field-input"
                placeholder="Enter 6-digit OTP"
                style={{ letterSpacing: '0.25em', fontWeight: '700', textAlign: 'center', marginBottom: '10px' }}
                required
              />
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: '8px' }}>
                <button
                  type="button"
                  onClick={handleRequestOtp}
                  disabled={loading || otpCooldown > 0}
                  style={{ background: 'none', border: 'none', color: '#806657', fontWeight: '600', fontSize: '0.83rem', cursor: otpCooldown > 0 ? 'default' : 'pointer', textDecoration: 'underline', padding: 0 }}
                >
                  {otpCooldown > 0 ? `Resend code in ${otpCooldown}s` : 'Resend verification code'}
                </button>
                <button
                  type="button"
                  onClick={() => { setOtpStep(false); setGuestOtp(''); setStatus({ type: '', message: '' }); }}
                  style={{ background: 'none', border: 'none', color: '#6b5748', fontSize: '0.83rem', cursor: 'pointer', textDecoration: 'underline', padding: 0 }}
                >
                  Change email or edit details
                </button>
              </div>
            </div>
          )}

          <button type="submit" className="btn-primary booking-submit-btn" disabled={loading}>
            <CalendarIcon size={18} />
            <span>{loading ? (otpStep ? 'Verifying & Confirming...' : 'Sending Code...') : (otpStep ? 'Verify & Confirm Appointment' : 'Confirm Appointment')}</span>
          </button>
        </form>
      </div>
    </div>
  );
};

export default Booking;