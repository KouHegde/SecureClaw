import { useState, useEffect } from 'react';
import axios from 'axios';
import { Shield, Activity, Settings, AlertTriangle, CheckCircle, Cpu, Zap, List } from 'lucide-react';
import { LineChart, Line, XAxis, YAxis, CartesianGrid, Tooltip, ResponsiveContainer } from 'recharts';

import './App.css';

const API_BASE = 'http://localhost:8080/api';

function App() {
  const [activeTab, setActiveTab] = useState('dashboard');
  const [metrics, setMetrics] = useState([]);
  const [events, setEvents] = useState([]);
  const [config, setConfig] = useState({ webhookUrl: '', webhookEnabled: false, emailAddress: '', emailEnabled: false });

  useEffect(() => {
    fetchData();
    const interval = setInterval(fetchData, 5000);
    return () => clearInterval(interval);
  }, []);

  const fetchData = async () => {
    try {
      const [metricsRes, eventsRes, configRes] = await Promise.all([
        axios.get(`${API_BASE}/metrics`),
        axios.get(`${API_BASE}/events`),
        axios.get(`${API_BASE}/config/alert`)
      ]);

      // Reverse metrics so the chart grows left to right
      setMetrics(metricsRes.data.reverse() || []);
      setEvents(eventsRes.data || []);
      setConfig(configRes.data || {});
    } catch (e) {
      console.error('Failed to fetch backend data. Is the Spring Boot daemon running?', e);
    }
  };

  const saveConfig = async () => {
    try {
      await axios.post(`${API_BASE}/config/alert`, config);
      alert('Configuration Saved!');
    } catch (e) {
      alert('Error saving configuration');
    }
  };

  const getSystemHealth = () => {
    const recentEvents = events.filter(e => new Date(e.timestamp) > new Date(Date.now() - 3600000));
    if (recentEvents.some(e => e.severity === 'CRITICAL')) return 'CRITICAL';
    if (recentEvents.some(e => e.severity === 'HIGH')) return 'WARNING';
    return 'HEALTHY';
  };

  const health = getSystemHealth();
  const currentMetric = metrics[metrics.length - 1] || {};
  const currentTokens = currentMetric.totalTokensUsed || 0;

  const securityEvents = events.filter((e: any) => e.type !== 'TASK_EVENT');
  const taskEvents = events.filter((e: any) => e.type === 'TASK_EVENT');

  return (
    <div className="app-container">
      {/* Sidebar */}
      <div className="sidebar">
        <div className="logo-area">
          <Shield size={32} className="logo-icon" />
          <h2>SecureClaw</h2>
        </div>

        <nav className="nav-menu">
          <button className={activeTab === 'dashboard' ? 'active' : ''} onClick={() => setActiveTab('dashboard')}>
            <Activity size={20} /> Dashboard
          </button>
          <button className={activeTab === 'events' ? 'active' : ''} onClick={() => setActiveTab('events')}>
            <AlertTriangle size={20} /> Security Events
          </button>
          <button className={activeTab === 'settings' ? 'active' : ''} onClick={() => setActiveTab('settings')}>
            <Settings size={20} /> Configuration
          </button>
        </nav>
      </div>

      {/* Main Content */}
      <div className="main-content">
        <header className="top-header">
          <h1>{activeTab.charAt(0).toUpperCase() + activeTab.slice(1)}</h1>

          <div className={`health-badge \${health.toLowerCase()}`}>
            {health === 'HEALTHY' && <CheckCircle size={16} />}
            {health === 'WARNING' && <AlertTriangle size={16} />}
            {health === 'CRITICAL' && <AlertTriangle size={16} />}
            <span>System Status: {health}</span>
          </div>
        </header>

        <div className="tab-content">
          {activeTab === 'dashboard' && (
            <div className="dashboard-grid">
              <div className="stat-cards">
                <div className="card">
                  <h3><Cpu size={18} /> Clawbot CPU</h3>
                  <p className="big-num">{currentMetric.cpuUsagePercent?.toFixed(1) || 0}%</p>
                </div>
                <div className="card">
                  <h3><Activity size={18} /> Clawbot RAM</h3>
                  <p className="big-num">{currentMetric.memoryUsageMb || 0} MB</p>
                </div>
                <div className="card">
                  <h3><Zap size={18} /> Tokens Used</h3>
                  <p className="big-num">{currentTokens.toLocaleString()}</p>
                </div>
                <div className="card">
                  <h3><AlertTriangle size={18} /> Threats Prevented</h3>
                  <p className="big-num threat-num">{securityEvents.length}</p>
                </div>
              </div>

              <div className="chart-container card">
                <h3><Activity size={20} /> System CPU / Memory Trends</h3>
                <div className="chart" style={{ height: 320 }}>
                  <ResponsiveContainer width="100%" height="100%">
                    <LineChart data={metrics} margin={{ top: 20, right: 30, left: 0, bottom: 0 }}>
                      <CartesianGrid strokeDasharray="3 3" vertical={false} />
                      <XAxis dataKey="timestamp" tickFormatter={(t) => new Date(t).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })} stroke="var(--text-tertiary)" tickMargin={10} />
                      <YAxis yAxisId="left" stroke="var(--text-tertiary)" tickFormatter={(val) => `${val}%`} />
                      <YAxis yAxisId="right" orientation="right" stroke="var(--text-tertiary)" tickFormatter={(val) => `${val}MB`} />
                      <Tooltip
                        labelFormatter={(t) => new Date(t).toLocaleString()}
                        contentStyle={{ backgroundColor: 'var(--bg-panel)', border: 'none', borderRadius: 'var(--radius-md)' }}
                      />
                      <Line yAxisId="left" type="monotone" dataKey="cpuUsagePercent" stroke="var(--brand-primary)" strokeWidth={3} dot={{ r: 4, fill: 'var(--bg-panel)', strokeWidth: 2 }} activeDot={{ r: 6, strokeWidth: 0 }} name="CPU" />
                      <Line yAxisId="right" type="monotone" dataKey="memoryUsageMb" stroke="var(--status-info)" strokeWidth={3} dot={{ r: 4, fill: 'var(--bg-panel)', strokeWidth: 2 }} activeDot={{ r: 6, strokeWidth: 0 }} name="Memory" />
                    </LineChart>
                  </ResponsiveContainer>
                </div>
              </div>

              {/* Task Tracker */}
              <div className="events-list card" style={{ marginTop: '24px' }}>
                <h3><List size={20} /> Recent Clawbot Tasks</h3>
                {taskEvents.length === 0 ? (
                  <p>No tasks executed recently.</p>
                ) : (
                  <table>
                    <thead>
                      <tr>
                        <th>Time</th>
                        <th>Task Details</th>
                      </tr>
                    </thead>
                    <tbody>
                      {taskEvents.slice(0, 10).map((ev: any, i: number) => (
                        <tr key={i}>
                          <td style={{ width: '200px', color: 'var(--text-tertiary)' }}>{new Date(ev.timestamp).toLocaleString()}</td>
                          <td style={{ fontWeight: 500 }}>{ev.description}</td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                )}
              </div>
            </div>
          )}

          {activeTab === 'events' && (
            <div className="events-list card">
              <h3><Shield size={20} /> Security Detections & Alerts</h3>
              {securityEvents.length === 0 ? (
                <p>No critical events detected recently. The system is secure.</p>
              ) : (
                <table>
                  <thead>
                    <tr>
                      <th>Time</th>
                      <th>Level</th>
                      <th>Type</th>
                      <th>Description</th>
                    </tr>
                  </thead>
                  <tbody>
                    {securityEvents.map((ev: any, i: number) => (
                      <tr key={i} className={`row-severity-\${ev.severity.toLowerCase()}`}>
                        <td>{new Date(ev.timestamp).toLocaleString()}</td>
                        <td><span className={`badge \${ev.severity.toLowerCase()}`}>{ev.severity}</span></td>
                        <td>{ev.type}</td>
                        <td>{ev.description}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              )}
            </div>
          )}

          {activeTab === 'settings' && (
            <div className="settings-panel card">
              <h3>Alert configuration</h3>
              <p>Configure where SecureClaw should send Automated Security Notifications.</p>

              <div className="form-group">
                <label>
                  <input type="checkbox" checked={config.webhookEnabled} onChange={(e) => setConfig({ ...config, webhookEnabled: e.target.checked })} />
                  Enable Webhook Alerts (Slack/Discord)
                </label>
                {config.webhookEnabled && (
                  <input type="text" placeholder="https://hooks.slack.com/services/..." value={config.webhookUrl} onChange={(e) => setConfig({ ...config, webhookUrl: e.target.value })} className="full-input" />
                )}
              </div>

              <div className="form-group">
                <label>
                  <input type="checkbox" checked={config.emailEnabled} onChange={(e) => setConfig({ ...config, emailEnabled: e.target.checked })} />
                  Enable Email Alerts
                </label>
                {config.emailEnabled && (
                  <input type="email" placeholder="security@company.com" value={config.emailAddress} onChange={(e) => setConfig({ ...config, emailAddress: e.target.value })} className="full-input" />
                )}
              </div>

              <button className="primary-btn mt-4" onClick={saveConfig}>Save Configuration</button>
            </div>
          )}
        </div>
      </div>
    </div>
  );
}

export default App;
