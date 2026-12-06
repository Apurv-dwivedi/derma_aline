import { useNavigate } from 'react-router-dom';
import { 
  MapPin, Phone, ExternalLink, ChevronRight, Clock
} from 'lucide-react';
import '../styles/pages.css';

const Home = () => {
  const navigate = useNavigate();

  return (
    <div className="internal-page">
      {/* Hero Section */}
      <div className="home-hero-card">
        <div className="home-hero-content">
          <div style={{
            color: '#6e5d53',
            fontSize: '0.84rem',
            fontWeight: '600',
            letterSpacing: '0.04em',
            marginBottom: '14px'
          }}>
            Derma Aline Aesthetics &bull; Rajouri Garden, New Delhi
          </div>

          <h1 style={{ 
            fontSize: 'clamp(2.1rem, 5vw, 3.2rem)', 
            color: 'var(--color-primary, #5a4638)', 
            fontFamily: 'var(--font-heading, serif)', 
            marginBottom: '18px',
            lineHeight: '1.2',
            fontWeight: '700'
          }}>
            Redefining Your Natural Radiance
          </h1>

          <p style={{ 
            fontSize: 'clamp(1rem, 2.5vw, 1.15rem)', 
            color: 'var(--text-light, #666666)', 
            maxWidth: '560px', 
            margin: '0 0 30px 0',
            lineHeight: '1.7'
          }}>
            Personalized dermatology, laser aesthetics, and skin rejuvenation led by certified skin practitioners in Rajouri Garden.
          </p>

          <div className="home-hero-actions">
            <button 
              className="btn-primary" 
              onClick={() => navigate('/booking')}
              style={{ display: 'flex', alignItems: 'center', gap: '8px', padding: '12px 26px', fontSize: '1rem' }}
            >
              <span>Book Consultation</span>
              <ChevronRight size={16} />
            </button>

            <button 
              onClick={() => navigate('/treatments')}
              style={{ 
                display: 'flex', 
                alignItems: 'center', 
                gap: '8px', 
                padding: '12px 24px', 
                fontSize: '1rem',
                backgroundColor: '#ffffff',
                color: '#5a4638',
                border: '1px solid #d9cbbe',
                borderRadius: '8px',
                fontWeight: '600',
                cursor: 'pointer'
              }}
            >
              <span>Explore Treatments</span>
            </button>
          </div>
        </div>
      </div>

      {/* Clinical Excellence Pillars */}
      <div style={{ 
        display: 'grid', 
        gridTemplateColumns: 'repeat(auto-fit, minmax(min(100%, 240px), 1fr))', 
        gap: '20px', 
        marginBottom: '60px' 
      }}>
        <div style={{ 
          background: 'var(--bg-white, #ffffff)', 
          padding: '24px', 
          borderRadius: '12px', 
          border: '1px solid #e6ded5', 
          boxShadow: '0 2px 10px rgba(0,0,0,0.02)' 
        }}>
          <h3 style={{ color: '#3a2d24', marginBottom: '8px', fontSize: '1.15rem', fontWeight: '600' }}>Certified Therapists</h3>
          <p style={{ color: '#7c6a5d', fontSize: '0.92rem', lineHeight: '1.6', margin: 0 }}>
            Experienced skin practitioners specializing in personalized dermatological and aesthetic protocols.
          </p>
        </div>

        <div style={{ 
          background: 'var(--bg-white, #ffffff)', 
          padding: '24px', 
          borderRadius: '12px', 
          border: '1px solid #e6ded5', 
          boxShadow: '0 2px 10px rgba(0,0,0,0.02)' 
        }}>
          <h3 style={{ color: '#3a2d24', marginBottom: '8px', fontSize: '1.15rem', fontWeight: '600' }}>FDA-Approved Tech</h3>
          <p style={{ color: '#7c6a5d', fontSize: '0.92rem', lineHeight: '1.6', margin: 0 }}>
            Medical-grade lasers and strict clinical sterilization standards for safety and consistent outcomes.
          </p>
        </div>

        <div style={{ 
          background: 'var(--bg-white, #ffffff)', 
          padding: '24px', 
          borderRadius: '12px', 
          border: '1px solid #e6ded5', 
          boxShadow: '0 2px 10px rgba(0,0,0,0.02)' 
        }}>
          <h3 style={{ color: '#3a2d24', marginBottom: '8px', fontSize: '1.15rem', fontWeight: '600' }}>Tailored Care Plans</h3>
          <p style={{ color: '#7c6a5d', fontSize: '0.92rem', lineHeight: '1.6', margin: 0 }}>
            Custom formulations and treatment schedules suited to your individual skin profile and concerns.
          </p>
        </div>

        <div style={{ 
          background: 'var(--bg-white, #ffffff)', 
          padding: '24px', 
          borderRadius: '12px', 
          border: '1px solid #e6ded5', 
          boxShadow: '0 2px 10px rgba(0,0,0,0.02)' 
        }}>
          <h3 style={{ color: '#3a2d24', marginBottom: '8px', fontSize: '1.15rem', fontWeight: '600' }}>Minimal Downtime</h3>
          <p style={{ color: '#7c6a5d', fontSize: '0.92rem', lineHeight: '1.6', margin: 0 }}>
            Gentle in-clinic aesthetic procedures designed for smooth recovery and daily routine comfort.
          </p>
        </div>
      </div>

      {/* Signature Treatments Spotlight */}
      <div style={{ marginBottom: '60px' }}>
        <div style={{ textAlign: 'center', marginBottom: '35px' }}>
          <h2 style={{ fontSize: 'clamp(1.6rem, 4vw, 2.2rem)', color: 'var(--color-primary, #5a4638)', fontFamily: 'var(--font-heading, serif)', marginBottom: '10px' }}>
            Signature Treatments
          </h2>
          <p style={{ color: '#7c6a5d', fontSize: '1rem', maxWidth: '600px', margin: '0 auto' }}>
            Targeted therapies for dermal hydration, skin clarity, and resurfacing.
          </p>
        </div>

        <div style={{ 
          display: 'grid', 
          gridTemplateColumns: 'repeat(auto-fit, minmax(min(100%, 260px), 1fr))', 
          gap: '20px' 
        }}>
          <div style={{ backgroundColor: '#ffffff', borderRadius: '12px', border: '1px solid #e6ded5', padding: '24px', display: 'flex', flexDirection: 'column', justifyContent: 'space-between' }}>
            <div>
              <h4 style={{ fontSize: '1.15rem', color: '#2c221e', margin: '0 0 10px 0', fontWeight: '600' }}>HydraFacial Glow</h4>
              <p style={{ fontSize: '0.9rem', color: '#666', lineHeight: '1.6', marginBottom: '16px' }}>
                Multi-step medical facial that extracts impurities, hydrates deeply, and infuses antioxidant peptides.
              </p>
            </div>
            <button 
              onClick={() => navigate('/booking?treatment=' + encodeURIComponent('HydraFacial Glow'))}
              style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', padding: '10px 14px', borderRadius: '8px', backgroundColor: '#fcf9f5', border: '1px solid #ded4c9', color: '#5a4638', fontWeight: '600', fontSize: '0.88rem', cursor: 'pointer' }}
            >
              <span>Book Appointment</span>
              <ChevronRight size={16} />
            </button>
          </div>

          <div style={{ backgroundColor: '#ffffff', borderRadius: '12px', border: '1px solid #e6ded5', padding: '24px', display: 'flex', flexDirection: 'column', justifyContent: 'space-between' }}>
            <div>
              <h4 style={{ fontSize: '1.15rem', color: '#2c221e', margin: '0 0 10px 0', fontWeight: '600' }}>Laser Hair Reduction</h4>
              <p style={{ fontSize: '0.9rem', color: '#666', lineHeight: '1.6', marginBottom: '16px' }}>
                Triple-wavelength diode technology delivering virtually painless, permanent follicle reduction for all skin types.
              </p>
            </div>
            <button 
              onClick={() => navigate('/booking?treatment=' + encodeURIComponent('Laser Hair Reduction'))}
              style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', padding: '10px 14px', borderRadius: '8px', backgroundColor: '#fcf9f5', border: '1px solid #ded4c9', color: '#5a4638', fontWeight: '600', fontSize: '0.88rem', cursor: 'pointer' }}
            >
              <span>Book Appointment</span>
              <ChevronRight size={16} />
            </button>
          </div>

          <div style={{ backgroundColor: '#ffffff', borderRadius: '12px', border: '1px solid #e6ded5', padding: '24px', display: 'flex', flexDirection: 'column', justifyContent: 'space-between' }}>
            <div>
              <h4 style={{ fontSize: '1.15rem', color: '#2c221e', margin: '0 0 10px 0', fontWeight: '600' }}>Carbon Laser Peel</h4>
              <p style={{ fontSize: '0.9rem', color: '#666', lineHeight: '1.6', marginBottom: '16px' }}>
                Hollywood carbon facial delivering immediate pore tightening, oil balance, and radiant porcelain clarity.
              </p>
            </div>
            <button 
              onClick={() => navigate('/booking?treatment=' + encodeURIComponent('Carbon Laser Peel'))}
              style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', padding: '10px 14px', borderRadius: '8px', backgroundColor: '#fcf9f5', border: '1px solid #ded4c9', color: '#5a4638', fontWeight: '600', fontSize: '0.88rem', cursor: 'pointer' }}
            >
              <span>Book Appointment</span>
              <ChevronRight size={16} />
            </button>
          </div>

          <div style={{ backgroundColor: '#ffffff', borderRadius: '12px', border: '1px solid #e6ded5', padding: '24px', display: 'flex', flexDirection: 'column', justifyContent: 'space-between' }}>
            <div>
              <h4 style={{ fontSize: '1.15rem', color: '#2c221e', margin: '0 0 10px 0', fontWeight: '600' }}>Skin Rejuvenation</h4>
              <p style={{ fontSize: '0.9rem', color: '#666', lineHeight: '1.6', marginBottom: '16px' }}>
                Collagen-stimulating micro-needling and gentle chemical peels for pigmentation, acne scars, and fine lines.
              </p>
            </div>
            <button 
              onClick={() => navigate('/booking?treatment=' + encodeURIComponent('Skin Rejuvenation'))}
              style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', padding: '10px 14px', borderRadius: '8px', backgroundColor: '#fcf9f5', border: '1px solid #ded4c9', color: '#5a4638', fontWeight: '600', fontSize: '0.88rem', cursor: 'pointer' }}
            >
              <span>Book Appointment</span>
              <ChevronRight size={16} />
            </button>
          </div>
        </div>
      </div>

      {/* Visit Our Clinic Section with Real Google Map & Contact Details */}
      <div style={{ marginBottom: '60px' }}>
        <h2 style={{ fontSize: 'clamp(1.6rem, 4vw, 2.2rem)', color: 'var(--color-primary, #5a4638)', fontFamily: 'var(--font-heading, serif)', textAlign: 'center', marginBottom: '30px' }}>
          Visit Our Clinic
        </h2>
        
        <div style={{ display: 'flex', gap: '30px', flexWrap: 'wrap' }}>
          
          <div style={{ 
            flex: '1', 
            minWidth: 'min(100%, 280px)', 
            backgroundColor: 'var(--color-primary, #5a4638)', 
            color: '#ffffff', 
            padding: '35px 28px', 
            borderRadius: '12px', 
            display: 'flex', 
            flexDirection: 'column', 
            justifyContent: 'space-between',
            boxShadow: '0 4px 15px rgba(0,0,0,0.06)' 
          }}>
            <div>
              <div style={{ display: 'flex', gap: '14px', alignItems: 'flex-start', marginBottom: '22px' }}>
                <MapPin size={24} style={{ flexShrink: 0, marginTop: '3px', color: '#d9cbbe' }} />
                <p style={{ fontSize: '0.98rem', lineHeight: '1.7', color: '#f5efe6', margin: 0 }}>
                  <strong style={{ color: '#ffffff', fontSize: '1.05rem' }}>Derma Aline Aesthetics Skin Clinic</strong><br/>
                  First Floor, F-121, near Roshan di Kulfi,<br/>
                  Main Market, Block F, Rajouri Garden,<br/>
                  New Delhi, Delhi, 110027, India
                </p>
              </div>

              <div style={{ display: 'flex', gap: '14px', alignItems: 'center', marginBottom: '20px' }}>
                <Clock size={22} style={{ flexShrink: 0, color: '#d9cbbe' }} />
                <p style={{ fontSize: '0.95rem', color: '#f5efe6', lineHeight: '1.5', margin: 0 }}>
                  <strong>Hours:</strong> Mon &ndash; Sun: 10:00 AM &ndash; 8:00 PM
                </p>
              </div>

              <div style={{ display: 'flex', gap: '14px', alignItems: 'center', marginBottom: '25px' }}>
                <Phone size={22} style={{ flexShrink: 0, color: '#d9cbbe' }} />
                <p style={{ fontSize: '0.95rem', color: '#f5efe6', lineHeight: '1.6', margin: 0 }}>
                  <a href="tel:9319544704" style={{ color: '#ffffff', textDecoration: 'none' }}>+91 93195 44704</a>
                </p>
              </div>
            </div>
            
            <a 
              href="https://www.google.com/maps/search/?api=1&query=Roshan+di+Kulfi+Block+F+Rajouri+Garden+New+Delhi" 
              target="_blank" 
              rel="noopener noreferrer" 
              style={{ 
                display: 'inline-flex', 
                alignItems: 'center', 
                justifyContent: 'center', 
                gap: '8px', 
                backgroundColor: '#ffffff', 
                color: '#3a2d24', 
                padding: '12px 20px', 
                borderRadius: '8px', 
                fontWeight: '700', 
                fontSize: '0.88rem', 
                textDecoration: 'none', 
                textTransform: 'uppercase', 
                letterSpacing: '0.5px', 
                width: 'fit-content' 
              }}>
              <span>Open in Google Maps</span>
              <ExternalLink size={16} />
            </a>
          </div>

          <div style={{ 
            flex: '1', 
            minWidth: 'min(100%, 280px)', 
            backgroundColor: '#ffffff', 
            border: '1px solid var(--border-light, #e2d9cf)', 
            borderRadius: '12px', 
            overflow: 'hidden', 
            minHeight: '320px', 
            boxShadow: '0 2px 10px rgba(0,0,0,0.03)' 
          }}>
            <iframe 
              title="Derma Aline Exact Location Map Home"
              src="https://maps.google.com/maps?q=Roshan%20di%20Kulfi,%20Block%20F,%20Rajouri%20Garden,%20New%20Delhi&t=&z=17&ie=UTF8&iwloc=&output=embed" 
              width="100%" 
              height="100%" 
              style={{ border: 0, minHeight: '320px' }} 
              allowFullScreen="" 
              loading="lazy" 
              referrerPolicy="no-referrer-when-downgrade">
            </iframe>
          </div>

        </div>
      </div>
    </div>
  );
};

export default Home;
