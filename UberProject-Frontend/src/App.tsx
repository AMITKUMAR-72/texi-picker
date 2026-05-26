import React, { useState, useEffect, useRef } from 'react';
import { BrowserRouter as Router, Routes, Route, useNavigate, Navigate, Link } from 'react-router-dom';

// API Configuration
const GATEWAY_URL = 'http://localhost:8080';
const WS_DISPATCH_URL = 'ws://localhost:8083';

interface User {
  id: number;
  name: string;
  email: string;
  role: 'RIDER' | 'DRIVER';
}

interface PriceEstimate {
  baseFare: number;
  distanceFare: number;
  durationFare: number;
  surgeMultiplier: number;
  totalFare: number;
  distanceKm: number;
  durationMinutes: number;
}

interface Trip {
  id: number;
  riderId: number;
  driverId: number | null;
  startLatitude: number;
  startLongitude: number;
  endLatitude: number;
  endLongitude: number;
  status: 'REQUESTED' | 'ACCEPTED' | 'ARRIVED' | 'IN_PROGRESS' | 'COMPLETED' | 'CANCELED';
  fare: number;
}

// Bounding Box around San Francisco area (lat: 37.76 to 37.80, lng: -122.44 to -122.39)
const getCoordinatesPct = (lat: number, lng: number) => {
  const latMin = 37.76;
  const latMax = 37.80;
  const lngMin = -122.44;
  const lngMax = -122.39;

  const top = ((latMax - lat) / (latMax - latMin)) * 100;
  const left = ((lng - lngMin) / (lngMax - lngMin)) * 100;

  return { 
    top: `${Math.min(95, Math.max(5, top))}%`, 
    left: `${Math.min(95, Math.max(5, left))}%` 
  };
};

export default function App() {
  return (
    <Router>
      <Routes>
        <Route path="/" element={<LoginView />} />
        <Route path="/rider" element={<RiderRouteWrapper />} />
        <Route path="/driver" element={<DriverRouteWrapper />} />
        <Route path="*" element={<Navigate to="/" replace />} />
      </Routes>
    </Router>
  );
}

// ---------------- COMMON HEADER ----------------
function Header({ user, onLogout }: { user: User; onLogout: () => void }) {
  return (
    <header>
      <h1>Texi Picker</h1>
      <div style={{ display: 'flex', gap: '1rem', alignItems: 'center' }}>
        <span>Logged as: <strong>{user.name}</strong> ({user.role})</span>
        <button className="secondary-btn" onClick={onLogout}>Logout</button>
      </div>
    </header>
  );
}

// ---------------- LOGIN/AUTH VIEW ----------------
function LoginView() {
  const navigate = useNavigate();
  const [isRegister, setIsRegister] = useState(false);
  const [name, setName] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [role, setRole] = useState<'RIDER' | 'DRIVER'>('RIDER');
  const [licenseNumber, setLicenseNumber] = useState('');
  const [errorMsg, setErrorMsg] = useState('');

  // Check if already logged in
  useEffect(() => {
    const savedUser = localStorage.getItem('user');
    if (savedUser) {
      const parsed = JSON.parse(savedUser) as User;
      navigate(parsed.role === 'RIDER' ? '/rider' : '/driver');
    }
  }, [navigate]);

  const handleAuth = async (e: React.FormEvent) => {
    e.preventDefault();
    setErrorMsg('');
    const endpoint = isRegister ? '/api/users/register' : '/api/users/login';
    const payload = isRegister 
      ? { name, email, password, role, licenseNumber } 
      : { email, password };

    try {
      const response = await fetch(`${GATEWAY_URL}${endpoint}`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(payload)
      });

      if (!response.ok) throw new Error('Authentication failed');

      let authUser: User;

      if (isRegister) {
        const data = await response.json();
        authUser = { id: data.id, name: data.name, email: data.email, role: data.role };
      } else {
        const token = await response.text();
        const mockId = token.includes('mock-jwt-token-for-user-') 
          ? parseInt(token.replace('mock-jwt-token-for-user-', '')) 
          : 999;
        
        authUser = {
          id: mockId,
          name: email.split('@')[0].toUpperCase(),
          email: email,
          role: email.toLowerCase().includes('driver') ? 'DRIVER' : 'RIDER'
        };
      }

      localStorage.setItem('user', JSON.stringify(authUser));
      navigate(authUser.role === 'RIDER' ? '/rider' : '/driver');
    } catch (err: any) {
      setErrorMsg(err.message || 'Error occurred');
    }
  };

  const handleQuickLogin = (role: 'RIDER' | 'DRIVER') => {
    const mockUser: User = {
      id: role === 'RIDER' ? 101 : 202,
      name: role === 'RIDER' ? 'Alice (Rider)' : 'Bob (Driver)',
      email: role === 'RIDER' ? 'alice@uber.com' : 'bob@uber.com',
      role: role
    };
    localStorage.setItem('user', JSON.stringify(mockUser));
    navigate(role === 'RIDER' ? '/rider' : '/driver');
  };

  return (
    <div className="container" style={{ maxWidth: '400px', margin: '4rem auto' }}>
      <h1 style={{ textAlign: 'center', marginBottom: '2rem' }}>Texi Picker</h1>
      <h2>{isRegister ? 'Create Account' : 'Sign In'}</h2>
      <form onSubmit={handleAuth} style={{ display: 'flex', flexDirection: 'column', gap: '1rem' }}>
        {isRegister && (
          <div className="form-group">
            <label>Name</label>
            <input required type="text" value={name} onChange={e => setName(e.target.value)} />
          </div>
        )}
        <div className="form-group">
          <label>Email</label>
          <input required type="email" value={email} onChange={e => setEmail(e.target.value)} />
        </div>
        <div className="form-group">
          <label>Password</label>
          <input required type="password" value={password} onChange={e => setPassword(e.target.value)} />
        </div>

        {isRegister && (
          <>
            <div className="form-group">
              <label>Role</label>
              <select value={role} onChange={e => setRole(e.target.value as any)}>
                <option value="RIDER">Rider</option>
                <option value="DRIVER">Driver</option>
              </select>
            </div>
            {role === 'DRIVER' && (
              <div className="form-group">
                <label>License Number</label>
                <input required type="text" value={licenseNumber} onChange={e => setLicenseNumber(e.target.value)} />
              </div>
            )}
          </>
        )}

        {errorMsg && <p style={{ color: 'var(--error)', fontSize: '0.85rem' }}>{errorMsg}</p>}

        <button type="submit" className="primary-btn">{isRegister ? 'Register' : 'Login'}</button>
      </form>

      <p style={{ marginTop: '1rem', textAlign: 'center', fontSize: '0.9rem' }}>
        <span style={{ color: '#888' }}>
          {isRegister ? 'Already have an account? ' : 'Need an account? '}
        </span>
        <button className="secondary-btn" style={{ border: 'none', background: 'none', textDecoration: 'underline' }} onClick={() => setIsRegister(!isRegister)}>
          {isRegister ? 'Login here' : 'Register here'}
        </button>
      </p>

      <div style={{ borderTop: '1px solid #eee', marginTop: '1.5rem', paddingTop: '1.5rem' }}>
        <p style={{ fontSize: '0.85rem', color: '#888', marginBottom: '0.5rem', textAlign: 'center' }}>Quick Testing Controls</p>
        <div style={{ display: 'flex', gap: '1rem', justifyContent: 'center' }}>
          <button className="secondary-btn" onClick={() => handleQuickLogin('RIDER')}>Mock Rider</button>
          <button className="secondary-btn" onClick={() => handleQuickLogin('DRIVER')}>Mock Driver</button>
        </div>
      </div>
    </div>
  );
}

// ---------------- RIDER ROUTE WRAPPER ----------------
function RiderRouteWrapper() {
  const navigate = useNavigate();
  const [user, setUser] = useState<User | null>(null);

  useEffect(() => {
    const savedUser = localStorage.getItem('user');
    if (!savedUser) {
      navigate('/');
    } else {
      const parsed = JSON.parse(savedUser) as User;
      if (parsed.role !== 'RIDER') {
        navigate('/driver');
      } else {
        setUser(parsed);
      }
    }
  }, [navigate]);

  const handleLogout = () => {
    localStorage.removeItem('user');
    navigate('/');
  };

  if (!user) return null;

  return <RiderDashboard user={user} onLogout={handleLogout} />;
}

// ---------------- DRIVER ROUTE WRAPPER ----------------
function DriverRouteWrapper() {
  const navigate = useNavigate();
  const [user, setUser] = useState<User | null>(null);

  useEffect(() => {
    const savedUser = localStorage.getItem('user');
    if (!savedUser) {
      navigate('/');
    } else {
      const parsed = JSON.parse(savedUser) as User;
      if (parsed.role !== 'DRIVER') {
        navigate('/rider');
      } else {
        setUser(parsed);
      }
    }
  }, [navigate]);

  const handleLogout = () => {
    localStorage.removeItem('user');
    navigate('/');
  };

  if (!user) return null;

  return <DriverDashboard user={user} onLogout={handleLogout} />;
}

// ---------------- RIDER DASHBOARD ----------------
function RiderDashboard({ user, onLogout }: { user: User; onLogout: () => void }) {
  const [startLat, setStartLat] = useState('37.7749');
  const [startLng, setStartLng] = useState('-122.4194');
  const [endLat, setEndLat] = useState('37.7891');
  const [endLng, setEndLng] = useState('-122.4014');
  const [priceEstimate, setPriceEstimate] = useState<PriceEstimate | null>(null);
  const [activeRiderTrip, setActiveRiderTrip] = useState<Trip | null>(null);
  const riderSocket = useRef<WebSocket | null>(null);

  useEffect(() => {
    const wsUrl = `${WS_DISPATCH_URL}/ws/rider/${user.id}`;
    const ws = new WebSocket(wsUrl);
    riderSocket.current = ws;

    ws.onmessage = (message) => {
      try {
        const event = JSON.parse(message.data);
        if (event.type === 'TRIP_UPDATE') {
          setActiveRiderTrip(prev => {
            if (prev && prev.id === event.tripId) {
              return { 
                ...prev, 
                status: event.status,
                driverId: event.driverId !== 'null' ? parseInt(event.driverId) : null
              };
            }
            return prev;
          });
          if (event.status === 'COMPLETED') {
            alert('Trip completed! Charged successfully via Stripe.');
            setActiveRiderTrip(null);
            setPriceEstimate(null);
          }
        }
      } catch (e) {
        console.error(e);
      }
    };

    return () => {
      ws.close();
    };
  }, [user]);

  const handleGetEstimate = async () => {
    try {
      const url = `${GATEWAY_URL}/api/pricing/estimate?startLatitude=${startLat}&startLongitude=${startLng}&endLatitude=${endLat}&endLongitude=${endLng}`;
      const res = await fetch(url);
      if (!res.ok) throw new Error('Estimate failed');
      const data = await res.json();
      setPriceEstimate(data);
    } catch (e) {
      alert('Error fetching pricing estimate.');
    }
  };

  const handleBookRide = async () => {
    try {
      const res = await fetch(`${GATEWAY_URL}/api/trips`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          riderId: user.id,
          startLatitude: parseFloat(startLat),
          startLongitude: parseFloat(startLng),
          endLatitude: parseFloat(endLat),
          endLongitude: parseFloat(endLng)
        })
      });
      if (!res.ok) throw new Error('Booking failed');
      const trip = await res.json();
      setActiveRiderTrip(trip);
    } catch (e) {
      alert('Error booking ride.');
    }
  };

  return (
    <div className="container">
      <Header user={user} onLogout={onLogout} />
      <div className="dashboard-grid">
        <div className="panel">
          <h2>Request a Ride</h2>
          <div className="form-group">
            <label>Pickup Latitude</label>
            <input type="text" value={startLat} onChange={e => setStartLat(e.target.value)} />
          </div>
          <div className="form-group">
            <label>Pickup Longitude</label>
            <input type="text" value={startLng} onChange={e => setStartLng(e.target.value)} />
          </div>
          <div className="form-group">
            <label>Dropoff Latitude</label>
            <input type="text" value={endLat} onChange={e => setEndLat(e.target.value)} />
          </div>
          <div className="form-group">
            <label>Dropoff Longitude</label>
            <input type="text" value={endLng} onChange={e => setEndLng(e.target.value)} />
          </div>

          <div style={{ display: 'flex', gap: '1rem', marginTop: '1rem' }}>
            <button className="secondary-btn" onClick={handleGetEstimate}>Estimate Fare</button>
            <button className="primary-btn" onClick={handleBookRide}>Book Ride</button>
          </div>

          {priceEstimate && (
            <div style={{ marginTop: '1.5rem', borderTop: '1px solid #ccc', paddingTop: '1rem' }}>
              <p>Distance: <strong>{priceEstimate.distanceKm} km</strong></p>
              <p>Est. Time: <strong>{priceEstimate.durationMinutes} mins</strong></p>
              <p>Surge Multiplier: <strong>{priceEstimate.surgeMultiplier}x</strong></p>
              <p style={{ fontSize: '1.2rem', marginTop: '0.5rem' }}>Total Fare: <strong>${priceEstimate.totalFare}</strong></p>
            </div>
          )}
        </div>

        <div className="panel">
          <h2>Trip Tracking Map</h2>
          {activeRiderTrip ? (
            <div style={{ marginBottom: '1rem' }}>
              <p>Trip ID: <strong>{activeRiderTrip.id}</strong></p>
              <p>Status: <span className={`badge status-${activeRiderTrip.status.toLowerCase()}`}>{activeRiderTrip.status}</span></p>
              <p>Driver ID: <strong>{activeRiderTrip.driverId || 'Searching...'}</strong></p>
            </div>
          ) : (
            <p style={{ color: '#888', marginBottom: '1rem' }}>No active bookings.</p>
          )}

          <div className="map-container">
            <div className="map-grid">
              {Array.from({ length: 100 }).map((_, i) => <div key={i} className="map-cell" />)}
            </div>
            <div className="map-marker rider" style={getCoordinatesPct(parseFloat(startLat), parseFloat(startLng))} title="Pickup" />
            <div className="map-marker destination" style={getCoordinatesPct(parseFloat(endLat), parseFloat(endLng))} title="Destination" />
            {activeRiderTrip && activeRiderTrip.driverId && (
              <div 
                className="map-marker driver" 
                style={getCoordinatesPct(
                  activeRiderTrip.status === 'IN_PROGRESS' 
                    ? (parseFloat(startLat) + parseFloat(endLat)) / 2 
                    : parseFloat(startLat) - 0.003,
                  activeRiderTrip.status === 'IN_PROGRESS'
                    ? (parseFloat(startLng) + parseFloat(endLng)) / 2
                    : parseFloat(startLng) - 0.003
                )}
                title="Driver"
              />
            )}
          </div>
        </div>
      </div>
    </div>
  );
}

// ---------------- DRIVER DASHBOARD ----------------
function DriverDashboard({ user, onLogout }: { user: User; onLogout: () => void }) {
  const [driverLat, setDriverLat] = useState('37.7700');
  const [driverLng, setDriverLng] = useState('-122.4300');
  const [isOnline, setIsOnline] = useState(false);
  const [activeDriverTrip, setActiveDriverTrip] = useState<Trip | null>(null);
  const [incomingOffer, setIncomingOffer] = useState<{
    tripId: number;
    riderId: number;
    startLatitude: number;
    startLongitude: number;
    endLatitude: number;
    endLongitude: number;
    fare: number;
  } | null>(null);

  const driverSocket = useRef<WebSocket | null>(null);
  const locationInterval = useRef<number | null>(null);

  useEffect(() => {
    if (isOnline) {
      const wsUrl = `${WS_DISPATCH_URL}/ws/driver/${user.id}`;
      const ws = new WebSocket(wsUrl);
      driverSocket.current = ws;

      ws.onmessage = (message) => {
        try {
          const event = JSON.parse(message.data);
          if (event.type === 'RIDE_OFFER') {
            setIncomingOffer(event);
          }
        } catch (e) {
          console.error(e);
        }
      };

      const reportLocation = async () => {
        try {
          await fetch(`${GATEWAY_URL}/api/location/drivers`, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({
              driverId: user.id.toString(),
              latitude: parseFloat(driverLat),
              longitude: parseFloat(driverLng)
            })
          });
        } catch (e) {
          console.error('Error updating location', e);
        }
      };

      reportLocation();
      const interval = setInterval(reportLocation, 5000);
      locationInterval.current = interval as any;

      return () => {
        ws.close();
        clearInterval(interval);
      };
    } else {
      if (driverSocket.current) driverSocket.current.close();
      if (locationInterval.current) clearInterval(locationInterval.current);
    }
  }, [isOnline, user, driverLat, driverLng]);

  const handleAcceptOffer = async () => {
    if (!incomingOffer) return;
    try {
      const res = await fetch(`${GATEWAY_URL}/api/trips/${incomingOffer.tripId}/accept?driverId=${user.id}`, {
        method: 'PUT'
      });
      if (!res.ok) throw new Error('Acceptance failed');
      const trip = await res.json();
      setActiveDriverTrip(trip);
      setIncomingOffer(null);
    } catch (e) {
      alert('Acceptance failed.');
    }
  };

  const handleProgressTrip = async (action: 'arrive' | 'start' | 'complete') => {
    if (!activeDriverTrip) return;
    try {
      const res = await fetch(`${GATEWAY_URL}/api/trips/${activeDriverTrip.id}/${action}`, {
        method: 'PUT'
      });
      if (!res.ok) throw new Error('Update failed');
      const trip = await res.json();
      if (action === 'complete') {
        alert('Ride complete! Payout registered.');
        setActiveDriverTrip(null);
      } else {
        setActiveDriverTrip(trip);
      }
    } catch (e) {
      alert('Failed to update trip.');
    }
  };

  return (
    <div className="container">
      <Header user={user} onLogout={onLogout} />
      <div className="dashboard-grid">
        <div className="panel">
          <h2>Driver Settings</h2>
          <div className="form-group">
            <label>Current Latitude</label>
            <input type="text" value={driverLat} onChange={e => setDriverLat(e.target.value)} />
          </div>
          <div className="form-group">
            <label>Current Longitude</label>
            <input type="text" value={driverLng} onChange={e => setDriverLng(e.target.value)} />
          </div>

          <div className="form-group" style={{ display: 'flex', flexDirection: 'row', alignItems: 'center', gap: '0.5rem', marginTop: '1.5rem' }}>
            <input 
              type="checkbox" 
              checked={isOnline} 
              onChange={e => setIsOnline(e.target.checked)} 
              style={{ width: '20px', height: '20px' }}
            />
            <label style={{ fontSize: '1rem', cursor: 'pointer' }}>Go Online (Broadcast Location)</label>
          </div>

          {activeDriverTrip && (
            <div style={{ marginTop: '1.5rem', borderTop: '1px solid #ccc', paddingTop: '1rem' }}>
              <h3>Active Ride: #{activeDriverTrip.id}</h3>
              <p>Rider ID: <strong>{activeDriverTrip.riderId}</strong></p>
              <p>Status: <span className={`badge status-${activeDriverTrip.status.toLowerCase()}`}>{activeDriverTrip.status}</span></p>
              <p>Fare: <strong>${activeDriverTrip.fare}</strong></p>

              <div style={{ display: 'flex', gap: '0.5rem', marginTop: '1rem' }}>
                {activeDriverTrip.status === 'ACCEPTED' && (
                  <button className="primary-btn" onClick={() => handleProgressTrip('arrive')}>Arrive at Pickup</button>
                )}
                {activeDriverTrip.status === 'ARRIVED' && (
                  <button className="primary-btn" onClick={() => handleProgressTrip('start')}>Start Trip</button>
                )}
                {activeDriverTrip.status === 'IN_PROGRESS' && (
                  <button className="primary-btn" onClick={() => handleProgressTrip('complete')}>Complete Trip</button>
                )}
              </div>
            </div>
          )}
        </div>

        <div className="panel" style={{ position: 'relative' }}>
          <h2>Map Panel</h2>
          <div className="map-container" style={{ height: '350px' }}>
            <div className="map-grid">
              {Array.from({ length: 100 }).map((_, i) => <div key={i} className="map-cell" />)}
            </div>
            <div className="map-marker driver" style={getCoordinatesPct(parseFloat(driverLat), parseFloat(driverLng))} title="My Location" />
            {activeDriverTrip && (
              <>
                <div className="map-marker rider" style={getCoordinatesPct(activeDriverTrip.startLatitude, activeDriverTrip.startLongitude)} title="Rider Pickup" />
                <div className="map-marker destination" style={getCoordinatesPct(activeDriverTrip.endLatitude, activeDriverTrip.endLongitude)} title="Destination" />
              </>
            )}

            {incomingOffer && (
              <div className="overlay">
                <h2>⚡ New Ride Offer!</h2>
                <p style={{ margin: '0.5rem 0', fontSize: '1.2rem' }}>Fare: <strong>${incomingOffer.fare}</strong></p>
                <div style={{ display: 'flex', gap: '1rem', marginTop: '1rem' }}>
                  <button className="primary-btn" onClick={handleAcceptOffer}>Accept</button>
                  <button className="secondary-btn" onClick={() => setIncomingOffer(null)}>Decline</button>
                </div>
              </div>
            )}
          </div>
        </div>
      </div>
    </div>
  );
}
