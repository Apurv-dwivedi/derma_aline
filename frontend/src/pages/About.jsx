import '../styles/pages.css';

const About = () => {
  return (
    <div className="internal-page">
      <div className="page-header about-page-header" style={{ textAlign: 'center', marginBottom: '50px' }}>
        <h1>About Derma Aline Aesthetics</h1>
        <p style={{ color: '#5a4638', maxWidth: '640px', margin: '10px auto 0 auto' }}>
          Clinical dermatology and personalized skin care in Rajouri Garden, New Delhi.
        </p>
      </div>

      {/* Main Split Section: Square Image on Left, Text & Details on Right */}
      <div style={{ display: 'flex', gap: '50px', flexWrap: 'wrap', alignItems: 'center', marginBottom: '60px' }}>
        
        {/* Left Side: Clinic Cosmetologist Portrait */}
        <div style={{ flex: '1', minWidth: 'min(100%, 280px)', maxWidth: '460px', margin: '0 auto' }}>
          <div style={{ aspectRatio: '3 / 4', width: '100%', borderRadius: 'var(--radius-lg)', overflow: 'hidden', border: '1px solid var(--border-light)', boxShadow: 'var(--shadow-soft)', backgroundColor: 'var(--bg-white)' }}>
            <img 
              src="/prisha-singh-cosmetologist.webp" 
              alt="Prisha Singh - Cosmetologist at Derma Aline Aesthetics" 
              decoding="async"
              fetchPriority="high"
              style={{ width: '100%', height: '100%', objectFit: 'cover', objectPosition: 'center', display: 'block' }} 
            />
          </div>
        </div>

        {/* Right Side: Philosophy & Info */}
        <div style={{ flex: '1.2', minWidth: 'min(100%, 280px)', display: 'flex', flexDirection: 'column', gap: '25px' }}>
          <div>
            <h2 style={{ fontSize: '2.2rem', color: 'var(--color-primary)', fontFamily: 'var(--font-heading)', marginBottom: '15px' }}>
              Our Philosophy & Vision
            </h2>
            <p style={{ color: 'var(--text-main)', lineHeight: '1.8', marginBottom: '15px', fontSize: '1.05rem' }}>
              Founded with a focus on healthy skin and natural results, <strong>Derma Aline Aesthetics</strong> is a skin clinic in Rajouri Garden dedicated to dermatological and aesthetic treatments.
            </p>
            <p style={{ color: 'var(--text-light)', lineHeight: '1.8', fontSize: '1rem' }}>
              Located in the Main Market of Rajouri Garden, New Delhi, our clinic pairs FDA-approved technologies with personalized assessment so every patient receives attentive, evidence-based care.
            </p>
          </div>

          <div style={{ display: 'flex', flexDirection: 'column', gap: '15px' }}>
            <div style={{ backgroundColor: 'var(--bg-white)', padding: '20px', borderRadius: 'var(--radius-md)', border: '1px solid var(--border-light)', boxShadow: 'var(--shadow-soft)' }}>
              <h3 style={{ fontSize: '1.1rem', color: 'var(--color-primary)', marginBottom: '5px' }}>Medical Safety First</h3>
              <p style={{ color: 'var(--text-light)', fontSize: '0.9rem', margin: 0 }}>Strict adherence to hygiene, sanitized environments, and expert-led supervision for all procedures.</p>
            </div>

            <div style={{ backgroundColor: 'var(--bg-white)', padding: '20px', borderRadius: 'var(--radius-md)', border: '1px solid var(--border-light)', boxShadow: 'var(--shadow-soft)' }}>
              <h3 style={{ fontSize: '1.1rem', color: 'var(--color-primary)', marginBottom: '5px' }}>Bespoke Treatments</h3>
              <p style={{ color: 'var(--text-light)', fontSize: '0.9rem', margin: 0 }}>Every skin type is unique; our customized treatment regimens target your specific skin goals effectively.</p>
            </div>
          </div>
        </div>

      </div>
    </div>
  );
};

export default About;