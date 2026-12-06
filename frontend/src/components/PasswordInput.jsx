import { useState } from 'react';
import { Eye, EyeOff } from 'lucide-react';

/**
 * Password input with built-in show/hide eye toggle.
 * Preserves parent styling while ensuring right padding prevents text overlap with the button.
 */
const PasswordInput = ({ style = {}, iconSize = 18, iconColor = '#8c7b70', ...props }) => {
  const [visible, setVisible] = useState(false);

  return (
    <div style={{ position: 'relative', width: '100%' }}>
      <input
        {...props}
        type={visible ? 'text' : 'password'}
        style={{
          width: '100%',
          boxSizing: 'border-box',
          ...style,
          paddingRight: '42px',
        }}
      />
      <button
        type="button"
        onClick={() => setVisible((prev) => !prev)}
        aria-label={visible ? 'Hide password' : 'Show password'}
        title={visible ? 'Hide password' : 'Show password'}
        style={{
          position: 'absolute',
          right: '10px',
          top: '50%',
          transform: 'translateY(-50%)',
          background: 'none',
          border: 'none',
          padding: '4px',
          display: 'flex',
          alignItems: 'center',
          justifyContent: 'center',
          color: iconColor,
          cursor: 'pointer',
        }}
      >
        {visible ? <EyeOff size={iconSize} /> : <Eye size={iconSize} />}
      </button>
    </div>
  );
};

export default PasswordInput;
