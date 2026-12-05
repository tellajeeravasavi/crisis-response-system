import React, { useState, useEffect } from 'react';
import { aiApi, incidentApi, planApi } from '../api';

export const AiAssistantPage = () => {
  const [query, setQuery] = useState('');
  const [selectedIncidentId, setSelectedIncidentId] = useState('');
  const [incidents, setIncidents] = useState([]);
  const [documents, setDocuments] = useState([]);
  const [conversation, setConversation] = useState([]);
  const [loading, setLoading] = useState(false);
  const [activeTab, setActiveTab] = useState('assistant'); // 'assistant' | 'knowledge' | 'plan-explainer'

  // Plan explainer state
  const [selectedPlanId, setSelectedPlanId] = useState('');
  const [planExplanation, setPlanExplanation] = useState(null);
  const [planLoading, setPlanLoading] = useState(false);

  useEffect(() => {
    loadInitialData();
  }, []);

  const loadInitialData = async () => {
    try {
      const [incRes, docRes] = await Promise.allSettled([
        incidentApi.list(),
        aiApi.documents()
      ]);
      if (incRes.status === 'fulfilled') {
        const list = incRes.value.data.content || incRes.value.data;
        setIncidents(list);
        if (list.length > 0) setSelectedIncidentId(list[0].id);
      }
      if (docRes.status === 'fulfilled') {
        setDocuments(docRes.value.data);
      }
    } catch (err) {
      console.error('Failed to load initial RAG data', err);
    }
  };

  const handleAsk = async (e) => {
    if (e) e.preventDefault();
    if (!query.trim()) return;

    const userMessage = { role: 'user', content: query, timestamp: new Date().toLocaleTimeString() };
    setConversation((prev) => [...prev, userMessage]);
    setLoading(true);
    const sentQuery = query;
    setQuery('');

    try {
      const res = await aiApi.query({
        question: sentQuery,
        incidentId: selectedIncidentId || null,
        topK: 4
      });

      const assistantMessage = {
        role: 'assistant',
        timestamp: new Date().toLocaleTimeString(),
        retrievedKnowledge: res.data.retrievedKnowledge || res.data.citations || [],
        systemData: res.data.systemData || {},
        answer: res.data.answer || res.data.response || 'No answer generated.',
        model: res.data.model || 'Grounded RAG Pipeline (Fallback)'
      };

      setConversation((prev) => [...prev, assistantMessage]);
    } catch (err) {
      const errorMessage = {
        role: 'assistant',
        timestamp: new Date().toLocaleTimeString(),
        answer: '⚠️ Query failed: ' + (err.response?.data?.message || err.message),
        isError: true
      };
      setConversation((prev) => [...prev, errorMessage]);
    } finally {
      setLoading(false);
    }
  };

  const handleQuickQuestion = (qText) => {
    setQuery(qText);
  };

  const handleExplainPlan = async () => {
    if (!selectedPlanId) return;
    setPlanLoading(true);
    try {
      const res = await aiApi.explainPlan(selectedPlanId);
      setPlanExplanation(res.data);
    } catch (err) {
      alert('Failed to explain plan: ' + (err.response?.data?.message || err.message));
    } finally {
      setPlanLoading(false);
    }
  };

  return (
    <div>
      <div className="page-header">
        <div>
          <h1 className="page-title">Grounded AI Operational Assistant</h1>
          <p className="page-subtitle">
            RAG-powered decision support grounded strictly in emergency operating procedures & real-time telemetry
          </p>
        </div>
        <div style={{ display: 'flex', gap: '8px' }}>
          <button
            className={`btn ${activeTab === 'assistant' ? 'btn-primary' : 'btn-secondary'}`}
            onClick={() => setActiveTab('assistant')}
          >
            💬 Triage & SOP Assistant
          </button>
          <button
            className={`btn ${activeTab === 'plan-explainer' ? 'btn-primary' : 'btn-secondary'}`}
            onClick={() => setActiveTab('plan-explainer')}
          >
            📋 Plan Explainer
          </button>
          <button
            className={`btn ${activeTab === 'knowledge' ? 'btn-primary' : 'btn-secondary'}`}
            onClick={() => setActiveTab('knowledge')}
          >
            📚 Knowledge Base ({documents.length})
          </button>
        </div>
      </div>

      {activeTab === 'assistant' && (
        <div className="grid grid-cols-3" style={{ gap: '20px' }}>
          {/* Main Chat Interface */}
          <div style={{ gridColumn: 'span 2', display: 'flex', flexDirection: 'column', gap: '16px' }}>
            {/* Conversation Log */}
            <div
              className="card"
              style={{
                minHeight: '440px',
                maxHeight: '620px',
                overflowY: 'auto',
                display: 'flex',
                flexDirection: 'column',
                gap: '16px',
                padding: '20px'
              }}
            >
              {conversation.length === 0 ? (
                <div style={{ margin: 'auto', textAlign: 'center', color: 'var(--text-muted)' }}>
                  <div style={{ fontSize: '2.5rem', marginBottom: '12px' }}>🛡️</div>
                  <h3 style={{ fontSize: '1.1rem', marginBottom: '6px' }}>Grounded Emergency Intelligence</h3>
                  <p style={{ maxWidth: '440px', fontSize: '0.85rem', lineHeight: '1.5' }}>
                    Ask operational questions about disaster response protocols, triage prioritization, route detours, or shelter guidelines.
                  </p>
                </div>
              ) : (
                conversation.map((msg, i) => (
                  <div
                    key={i}
                    style={{
                      alignSelf: msg.role === 'user' ? 'flex-end' : 'flex-start',
                      maxWidth: '90%',
                      display: 'flex',
                      flexDirection: 'column',
                      gap: '4px'
                    }}
                  >
                    <div style={{ fontSize: '0.75rem', color: 'var(--text-muted)', textAlign: msg.role === 'user' ? 'right' : 'left' }}>
                      {msg.role === 'user' ? 'Operator' : `AI Assistant • ${msg.model || 'RAG'}`} • {msg.timestamp}
                    </div>

                    {msg.role === 'user' ? (
                      <div
                        style={{
                          background: 'var(--primary-color)',
                          color: '#ffffff',
                          padding: '10px 16px',
                          borderRadius: '16px 16px 2px 16px',
                          fontSize: '0.9rem'
                        }}
                      >
                        {msg.content}
                      </div>
                    ) : (
                      <div
                        style={{
                          background: 'var(--bg-card)',
                          border: '1px solid var(--border-color)',
                          borderRadius: '16px 16px 16px 2px',
                          padding: '16px',
                          fontSize: '0.9rem',
                          display: 'flex',
                          flexDirection: 'column',
                          gap: '12px'
                        }}
                      >
                        {/* 3-Block Grounded Response */}
                        {msg.retrievedKnowledge && msg.retrievedKnowledge.length > 0 && (
                          <div style={{ background: 'var(--bg-main)', padding: '10px 14px', borderRadius: 'var(--radius)', borderLeft: '3px solid var(--accent-color)' }}>
                            <div style={{ fontSize: '0.75rem', fontWeight: 600, color: 'var(--accent-color)', textTransform: 'uppercase', marginBottom: '6px' }}>
                              [1. RETRIEVED KNOWLEDGE CHUNKS]
                            </div>
                            <ul style={{ margin: 0, paddingLeft: '18px', fontSize: '0.8rem', color: 'var(--text-secondary)' }}>
                              {msg.retrievedKnowledge.map((k, kIdx) => (
                                <li key={kIdx} style={{ marginBottom: '4px' }}>
                                  <strong>{k.documentTitle || k.title || 'Guideline'}:</strong> "{typeof k === 'string' ? k : k.content || k.snippet}"
                                </li>
                              ))}
                            </ul>
                          </div>
                        )}

                        {msg.systemData && Object.keys(msg.systemData).length > 0 && (
                          <div style={{ background: 'var(--bg-main)', padding: '10px 14px', borderRadius: 'var(--radius)', borderLeft: '3px solid var(--info-color)' }}>
                            <div style={{ fontSize: '0.75rem', fontWeight: 600, color: 'var(--info-color)', textTransform: 'uppercase', marginBottom: '6px' }}>
                              [2. ACTIVE SYSTEM TELEMETRY]
                            </div>
                            <div style={{ fontSize: '0.8rem', color: 'var(--text-secondary)' }}>
                              {JSON.stringify(msg.systemData)}
                            </div>
                          </div>
                        )}

                        <div>
                          <div style={{ fontSize: '0.75rem', fontWeight: 600, color: 'var(--success-color)', textTransform: 'uppercase', marginBottom: '4px' }}>
                            [3. GROUNDED RECOMMENDATION]
                          </div>
                          <div style={{ lineHeight: '1.6', color: 'var(--text-main)', whiteSpace: 'pre-wrap' }}>
                            {msg.answer}
                          </div>
                        </div>
                      </div>
                    )}
                  </div>
                ))
              )}

              {loading && (
                <div style={{ alignSelf: 'flex-start', color: 'var(--text-muted)', fontSize: '0.85rem' }}>
                  ⏳ Retrieving SOP vector embeddings and synthesizing answer...
                </div>
              )}
            </div>

            {/* Input Form */}
            <form onSubmit={handleAsk} style={{ display: 'flex', gap: '10px' }}>
              <input
                type="text"
                className="form-control"
                placeholder="Ask an emergency protocol question..."
                value={query}
                onChange={(e) => setQuery(e.target.value)}
                disabled={loading}
              />
              <button type="submit" className="btn btn-primary" disabled={loading || !query.trim()}>
                Ask AI
              </button>
            </form>
          </div>

          {/* Context & Suggested Queries Sidebar */}
          <div style={{ display: 'flex', flexDirection: 'column', gap: '16px' }}>
            <div className="card">
              <div className="card-header">
                <h3 className="card-title">Live Incident Context</h3>
              </div>
              <div className="form-group" style={{ marginBottom: 0 }}>
                <label className="form-label">Attach Context to Query</label>
                <select
                  className="form-control"
                  value={selectedIncidentId}
                  onChange={(e) => setSelectedIncidentId(e.target.value)}
                >
                  <option value="">None (General SOP Guidance)</option>
                  {incidents.map((inc) => (
                    <option key={inc.id} value={inc.id}>
                      {inc.title} ({inc.disasterType})
                    </option>
                  ))}
                </select>
              </div>
            </div>

            <div className="card">
              <div className="card-header">
                <h3 className="card-title">Prompt Templates</h3>
              </div>
              <div style={{ display: 'flex', flexDirection: 'column', gap: '8px' }}>
                <button
                  className="btn btn-secondary"
                  style={{ textAlign: 'left', fontSize: '0.8rem', padding: '8px 10px', height: 'auto', whiteSpace: 'normal' }}
                  onClick={() => handleQuickQuestion('What is the triage priority protocol for elderly and vulnerable patients in flooded zones?')}
                >
                  🌊 Vulnerable triage in flood zones
                </button>
                <button
                  className="btn btn-secondary"
                  style={{ textAlign: 'left', fontSize: '0.8rem', padding: '8px 10px', height: 'auto', whiteSpace: 'normal' }}
                  onClick={() => handleQuickQuestion('How should hospital rerouting occur when an ICU exceeds 85% capacity?')}
                >
                  🏥 ICU threshold & rerouting rule
                </button>
                <button
                  className="btn btn-secondary"
                  style={{ textAlign: 'left', fontSize: '0.8rem', padding: '8px 10px', height: 'auto', whiteSpace: 'normal' }}
                  onClick={() => handleQuickQuestion('What is the mandatory baseline resource guarantee for isolated disaster sectors?')}
                >
                  ⚖️ Isolated sector resource guarantees
                </button>
                <button
                  className="btn btn-secondary"
                  style={{ textAlign: 'left', fontSize: '0.8rem', padding: '8px 10px', height: 'auto', whiteSpace: 'normal' }}
                  onClick={() => handleQuickQuestion('What are the protocols for setting up temporary emergency relief shelters?')}
                >
                  ⛺ Temporary shelter establishment
                </button>
              </div>
            </div>
          </div>
        </div>
      )}

      {activeTab === 'plan-explainer' && (
        <div className="card">
          <div className="card-header">
            <div>
              <h2 className="card-title">Explain Response Plan</h2>
              <p style={{ fontSize: '0.85rem', color: 'var(--text-muted)' }}>
                Provides an interpretable, transparent audit narrative for algorithmic allocation decisions
              </p>
            </div>
          </div>

          <div style={{ display: 'flex', gap: '12px', marginBottom: '20px', alignItems: 'center' }}>
            <input
              type="text"
              className="form-control"
              placeholder="Enter Response Plan UUID (e.g. from Response Plans tab)"
              style={{ width: '400px' }}
              value={selectedPlanId}
              onChange={(e) => setSelectedPlanId(e.target.value)}
            />
            <button
              className="btn btn-primary"
              onClick={handleExplainPlan}
              disabled={planLoading || !selectedPlanId.trim()}
            >
              {planLoading ? 'Generating Explanation...' : '🔍 Generate Explanation'}
            </button>
          </div>

          {planExplanation && (
            <div style={{ background: 'var(--bg-main)', padding: '20px', borderRadius: 'var(--radius)', border: '1px solid var(--border-color)' }}>
              <h3 style={{ fontSize: '1rem', color: 'var(--accent-color)', marginBottom: '12px' }}>
                Algorithmic Plan Narrative
              </h3>
              <div style={{ whiteSpace: 'pre-wrap', lineHeight: '1.6', fontSize: '0.9rem' }}>
                {planExplanation.explanation || planExplanation.summary || JSON.stringify(planExplanation, null, 2)}
              </div>
            </div>
          )}
        </div>
      )}

      {activeTab === 'knowledge' && (
        <div className="card">
          <div className="card-header">
            <div>
              <h2 className="card-title">Indexed Knowledge Base Documents</h2>
              <p style={{ fontSize: '0.85rem', color: 'var(--text-muted)' }}>
                Standard Operating Procedures chunked and indexed with pgvector for grounded retrieval
              </p>
            </div>
          </div>

          <div className="grid grid-cols-2" style={{ gap: '16px' }}>
            {documents.length === 0 ? (
              <div style={{ color: 'var(--text-muted)', padding: '20px' }}>Loading guideline documents...</div>
            ) : (
              documents.map((doc) => (
                <div
                  key={doc.id}
                  style={{
                    background: 'var(--bg-main)',
                    padding: '16px',
                    borderRadius: 'var(--radius)',
                    border: '1px solid var(--border-color)'
                  }}
                >
                  <div style={{ display: 'flex', justifyContent: 'space-between', marginBottom: '6px' }}>
                    <strong style={{ fontSize: '0.95rem' }}>{doc.title}</strong>
                    <span style={{ fontSize: '0.75rem', background: 'var(--border-color)', padding: '2px 8px', borderRadius: '4px' }}>
                      {doc.category || 'SOP'}
                    </span>
                  </div>
                  <p style={{ fontSize: '0.8rem', color: 'var(--text-secondary)', margin: '4px 0 10px 0' }}>
                    {doc.description || 'Disaster operating procedure protocol'}
                  </p>
                  <div style={{ fontSize: '0.75rem', color: 'var(--text-muted)' }}>
                    Chunks: {doc.chunkCount ?? 4} chunks indexed • pgvector cosine distance
                  </div>
                </div>
              ))
            )}
          </div>
        </div>
      )}
    </div>
  );
};
