import { useState, useEffect } from 'react';
import { useSearchParams } from 'react-router-dom';
import { Calendar as CalendarIcon, Clock, User, Phone, Mail, FileText, Sparkles } from 'lucide-react';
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

  const handleSubmit = async (e) => {
    e.preventDefault();
    if (!formData.consent) {
      setStatus({ type: 'error', message: 'You must agree to the privacy policy to book an appointment.' });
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
        website: formData.website
      };
      const res = await API.post('/appointments', payload);
      
      setStatus({ type: 'success', message: res.data?.message || 'Booking confirmed! We will contact you shortly.' });
      setSlotAvailability(null);
      setFormData({ ...formData, appointmentDate: '', appointmentTime: '10:00 AM', notes: '', consent: false });
    } catch (error) {
      const errMsg = error.response?.data?.message || error.response?.data || 'Failed to book appointment. Please check your details.';
      setStatus({ type: 'error', message: typeof errMsg === 'string' ? errMsg : 'Failed to book appointment. Please try again later.' });
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="internal-page booking-page-bg">
      <div className="page-header booking-header-card">
        <h1>Book Your Consultation</h1>
        <div className="booking-header-divider" aria-hidden="true">
          <span className="booking-header-line" />
          <Sparkles size={15} />
          <span className="booking-header-line" />
        </div>
        <p>
          Schedule a personalized skin assessment with our expert dermatologists.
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
              <label className="form-label booking-field-label"><User size={15} color="#806657" /> Full Name</label>
              <input type="text" name="patientName" value={formData.patientName} onChange={handleInputChange} className="form-input booking-field-input" placeholder="Your full name" required />
            </div>
            <div className="form-group">
              <label className="form-label booking-field-label"><Phone size={15} color="#806657" /> Phone Number</label>
              <input type="tel" name="phone" value={formData.phone} onChange={handleInputChange} className="form-input booking-field-input" placeholder="+91 98765 43210" required />
            </div>
          </div>

          <div className="form-group" style={{ marginBottom: '18px' }}>
            <label className="form-label booking-field-label"><Mail size={15} color="#806657" /> Email Address</label>
            <input type="email" name="email" value={formData.email} onChange={handleInputChange} className="form-input booking-field-input" placeholder="you@example.com" required />
          </div>

          <div className="form-group" style={{ marginBottom: '18px' }}>
            <label className="form-label booking-field-label"><Sparkles size={15} color="#806657" /> Select Treatment</label>
            <select name="treatmentName" value={formData.treatmentName} onChange={handleInputChange} className="form-input booking-field-input" required>
              {treatments.length === 0 ? <option value="">Loading treatments...</option> : null}
              {treatments.map((t) => <option key={t.id} value={t.name}>{t.name}</option>)}
            </select>
          </div>

          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(min(100%, 220px), 1fr))', gap: '16px', marginBottom: '18px' }}>
            <div className="form-group">
              <label className="form-label booking-field-label"><CalendarIcon size={15} color="#806657" /> Preferred Date</label>
              <input type="date" name="appointmentDate" value={formData.appointmentDate} onChange={handleInputChange} className="form-input booking-field-input" required min={getTodayLocalDateString()} />
            </div>
            <div className="form-group">
              <label className="form-label booking-field-label"><Clock size={15} color="#806657" /> Preferred Time</label>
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
            <label className="form-label booking-field-label"><FileText size={15} color="#806657" /> Optional Notes</label>
            <textarea name="notes" value={formData.notes} onChange={handleInputChange} className="form-input booking-field-input" rows="3" placeholder="Any specific skin concerns?"></textarea>
          </div>

          {/* Privacy & Data Consent Checkbox */}
          <div className="booking-consent-box">
            <input type="checkbox" name="consent" checked={formData.consent} onChange={handleInputChange} id="consent-checkbox" style={{ marginTop: '3px', width: '17px', height: '17px', cursor: 'pointer', flexShrink: 0 }} />
            <label htmlFor="consent-checkbox" style={{ fontSize: '0.86rem', color: '#5a4638', cursor: 'pointer', lineHeight: '1.45' }}>
              I consent to Derma Aline collecting and securely storing my provided medical details and contact information in accordance with the <a href="/privacy" target="_blank" style={{ color: '#2b7bb9', fontWeight: '600', textDecoration: 'underline' }}>Privacy Policy</a>.
            </label>
          </div>

          <button type="submit" className="btn-primary booking-submit-btn" disabled={loading}>
            <CalendarIcon size={18} />
            <span>{loading ? 'Confirming...' : 'Confirm Appointment'}</span>
          </button>
        </form>
      </div>
    </div>
  );
};

export default Booking;