import { Shield } from 'lucide-react';
import '../styles/pages.css';

const Privacy = () => {
  return (
    <div className="internal-page">
      <div className="page-header" style={{ textAlign: 'center', maxWidth: '800px', margin: '0 auto 40px auto' }}>
        <Shield size={44} color="var(--color-accent)" style={{ margin: '0 auto 18px auto' }} />
        <h1>Privacy Policy & Data Protection</h1>
        <p style={{ color: 'var(--text-light)', marginTop: '10px' }}>
          Last Updated: December 2026
        </p>
      </div>

      <div style={{ maxWidth: '820px', margin: '0 auto', backgroundColor: 'var(--bg-white)', padding: 'clamp(22px, 4vw, 50px)', borderRadius: 'var(--radius-lg)', boxShadow: 'var(--shadow-soft)', border: '1px solid var(--border-light)', lineHeight: '1.8', color: 'var(--text-color)' }}>

        <h3 style={{ color: 'var(--color-primary)', fontSize: '1.3rem', marginBottom: '12px' }}>1. Clinic Data Controller & Contact</h3>
        <p style={{ marginBottom: '26px' }}>
          This website and patient portal are operated by <strong>Derma Aline Aesthétics Skin Clinic</strong>, located at First Floor, F-121, near Roshan di Kulfi, Main Market, Block F, Rajouri Garden, New Delhi, 110027. For privacy questions or data requests, contact our clinic desk at <a href="mailto:dermaalineaesthetics@gmail.com" style={{ color: 'var(--color-primary)', fontWeight: '600' }}>dermaalineaesthetics@gmail.com</a> or <a href="tel:9319544704" style={{ color: 'var(--color-primary)', fontWeight: '600' }}>+91 93195 44704</a>.
        </p>

        <h3 style={{ color: 'var(--color-primary)', fontSize: '1.3rem', marginBottom: '12px' }}>2. Information We Collect & Why</h3>
        <div style={{ marginBottom: '26px' }}>
          We collect only the personal and consultation information necessary to deliver dermatological care and manage clinic operations:
          <ul style={{ paddingLeft: '20px', marginTop: '10px' }}>
            <li><strong>Booking & Contact Details:</strong> Full name, verified email address, and phone number so we can confirm, reschedule, or follow up on appointments and respond to consultation enquiries.</li>
            <li><strong>Consultation Notes & Treatment History:</strong> Skin concerns you share when booking and clinical session aftercare notes recorded by our practitioners to support continuity of care.</li>
            <li><strong>Account Credentials & Security Logs:</strong> Cryptographically hashed passwords (never stored in plaintext), short-lived one-time verification codes (OTPs), and administrative audit logs used to verify identity and prevent abuse.</li>
          </ul>
        </div>

        <h3 style={{ color: 'var(--color-primary)', fontSize: '1.3rem', marginBottom: '12px' }}>3. Security Safeguards</h3>
        <p style={{ marginBottom: '26px' }}>
          All traffic between your browser, our portal, and clinic APIs is protected in transit over HTTPS/TLS. Account passwords and OTP codes are hashed with BCrypt, portal routes enforce JWT-based authentication with backend role-based access control (separating Customer, Staff, and Clinic Owner portals), and guest booking requests require email OTP verification before confirming a slot. While we apply industry-standard technical safeguards to protect patient data, no clinic or internet system can guarantee absolute security, and we do not claim external regulatory certifications where none have been formally audited.
        </p>

        <h3 style={{ color: 'var(--color-primary)', fontSize: '1.3rem', marginBottom: '12px' }}>4. Data Retention & Deletion Procedures</h3>
        <p style={{ marginBottom: '26px' }}>
          We retain your portal profile, appointment history, and clinical treatment notes only for as long as your account remains active or as required for ongoing dermatological care and lawful medical recordkeeping. Expired OTP verification codes and temporary rate-limit records are purged automatically. You may request access to, correction of, or deletion of your personal portal profile and contact records at any time by emailing <a href="mailto:dermaalineaesthetics@gmail.com" style={{ color: 'var(--color-primary)', fontWeight: '600' }}>dermaalineaesthetics@gmail.com</a> from your registered email address or calling +91 93195 44704. Identity verification will be completed before processing deletion requests, and security audit logs may be retained in minimal form to document administrative compliance.
        </p>

        <h3 style={{ color: 'var(--color-primary)', fontSize: '1.3rem', marginBottom: '12px' }}>5. Third-Party Service Providers</h3>
        <p style={{ marginBottom: '0' }}>
          We do not sell or rent client information. Essential infrastructure providers—such as our cloud hosting, managed PostgreSQL database, transactional email delivery, and optional Google Sign-In identity provider—process data solely to operate clinic booking, verification, and portal services on our behalf.
        </p>
      </div>
    </div>
  );
};

export default Privacy;