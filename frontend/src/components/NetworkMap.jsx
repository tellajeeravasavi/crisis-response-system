import React, { useState } from 'react';

export const NetworkMap = ({
  nodes = [],
  roads = [],
  highlightedPath = [],
  onRoadClick = null,
  zones = [],
  selectedNode = null,
  onNodeClick = null
}) => {
  const [hoveredRoad, setHoveredRoad] = useState(null);
  const [hoveredNode, setHoveredNode] = useState(null);

  if (!nodes || nodes.length === 0) {
    return (
      <div style={{
        height: '420px',
        display: 'flex',
        alignItems: 'center',
        justifyContent: 'center',
        backgroundColor: '#0b1120',
        borderRadius: 'var(--radius-md)',
        border: '1px solid var(--border-color)',
        color: 'var(--text-muted)'
      }}>
        No network nodes found. Start backend or seed demo data.
      </div>
    );
  }

  // Calculate bounding box for geographic coordinates
  const lats = nodes.map(n => n.latitude);
  const lons = nodes.map(n => n.longitude);
  const minLat = Math.min(...lats);
  const maxLat = Math.max(...lats);
  const minLon = Math.min(...lons);
  const maxLon = Math.max(...lons);

  // Projection to SVG viewBox (width: 800, height: 480 with padding)
  const pad = 50;
  const width = 800;
  const height = 480;

  const projectX = (lon) => {
    if (maxLon === minLon) return width / 2;
    return pad + ((lon - minLon) / (maxLon - minLon)) * (width - 2 * pad);
  };

  const projectY = (lat) => {
    if (maxLat === minLat) return height / 2;
    // Invert latitude so north is up
    return height - (pad + ((lat - minLat) / (maxLat - minLat)) * (height - 2 * pad));
  };

  const nodeMap = new Map();
  nodes.forEach(n => nodeMap.set(n.id, n));

  const isHighlighted = (srcId, dstId) => {
    if (!highlightedPath || highlightedPath.length < 2) return false;
    for (let i = 0; i < highlightedPath.length - 1; i++) {
      const a = highlightedPath[i];
      const b = highlightedPath[i + 1];
      if ((a === srcId && b === dstId) || (a === dstId && b === srcId)) {
        return true;
      }
    }
    return false;
  };

  return (
    <div style={{
      position: 'relative',
      backgroundColor: '#0a0f1d',
      borderRadius: 'var(--radius-md)',
      border: '1px solid var(--border-color)',
      overflow: 'hidden'
    }}>
      <div style={{
        position: 'absolute',
        top: '12px',
        left: '16px',
        zIndex: 10,
        display: 'flex',
        gap: '12px',
        fontSize: '0.75rem',
        backgroundColor: 'rgba(15, 23, 42, 0.85)',
        padding: '6px 12px',
        borderRadius: '6px',
        border: '1px solid var(--border-color)'
      }}>
        <span style={{ display: 'flex', alignItems: 'center', gap: '4px' }}>
          <span style={{ width: '10px', height: '10px', borderRadius: '50%', background: '#3b82f6' }}></span> Town Node
        </span>
        <span style={{ display: 'flex', alignItems: 'center', gap: '4px' }}>
          <span style={{ width: '16px', height: '3px', background: '#10b981' }}></span> Open Road
        </span>
        <span style={{ display: 'flex', alignItems: 'center', gap: '4px' }}>
          <span style={{ width: '16px', height: '3px', background: '#ef4444', borderBottom: '2px dashed #ef4444' }}></span> Blocked Road
        </span>
        {highlightedPath.length > 0 && (
          <span style={{ display: 'flex', alignItems: 'center', gap: '4px', color: '#60a5fa' }}>
            <span style={{ width: '16px', height: '4px', background: '#3b82f6' }}></span> Active Route
          </span>
        )}
      </div>

      <svg viewBox={`0 0 ${width} ${height}`} style={{ width: '100%', height: 'auto', display: 'block' }}>
        {/* Grid pattern background */}
        <defs>
          <pattern id="grid" width="40" height="40" patternUnits="userSpaceOnUse">
            <path d="M 40 0 L 0 0 0 40" fill="none" stroke="rgba(51, 65, 85, 0.25)" strokeWidth="0.8"/>
          </pattern>
        </defs>
        <rect width={width} height={height} fill="url(#grid)" />

        {/* Roads (Edges) */}
        {roads.map((road) => {
          const src = nodeMap.get(road.sourceNodeId);
          const dst = nodeMap.get(road.destinationNodeId);
          if (!src || !dst) return null;

          const x1 = projectX(src.longitude);
          const y1 = projectY(src.latitude);
          const x2 = projectX(dst.longitude);
          const y2 = projectY(dst.latitude);

          const isBlocked = road.status === 'BLOCKED';
          const highlighted = isHighlighted(road.sourceNodeId, road.destinationNodeId);

          let strokeColor = '#334155';
          let strokeWidth = 2.5;
          let strokeDasharray = 'none';

          if (highlighted) {
            strokeColor = '#3b82f6';
            strokeWidth = 5;
          } else if (isBlocked) {
            strokeColor = '#ef4444';
            strokeWidth = 3;
            strokeDasharray = '6 4';
          } else if (road.riskLevel === 'HIGH') {
            strokeColor = '#f97316';
          } else {
            strokeColor = '#10b981';
          }

          return (
            <g key={road.id} style={{ cursor: onRoadClick ? 'pointer' : 'default' }}>
              <line
                x1={x1}
                y1={y1}
                x2={x2}
                y2={y2}
                stroke={strokeColor}
                strokeWidth={strokeWidth}
                strokeDasharray={strokeDasharray}
                strokeLinecap="round"
                onMouseEnter={() => setHoveredRoad(road)}
                onMouseLeave={() => setHoveredRoad(null)}
                onClick={() => onRoadClick && onRoadClick(road)}
              />
              {/* Invisible wider target for easier clicking */}
              <line
                x1={x1}
                y1={y1}
                x2={x2}
                y2={y2}
                stroke="transparent"
                strokeWidth="16"
                onClick={() => onRoadClick && onRoadClick(road)}
                onMouseEnter={() => setHoveredRoad(road)}
                onMouseLeave={() => setHoveredRoad(null)}
              />
            </g>
          );
        })}

        {/* Nodes (Vertices) */}
        {nodes.map((node) => {
          const cx = projectX(node.longitude);
          const cy = projectY(node.latitude);
          const isSelected = selectedNode && selectedNode.id === node.id;

          return (
            <g
              key={node.id}
              transform={`translate(${cx}, ${cy})`}
              style={{ cursor: onNodeClick ? 'pointer' : 'default' }}
              onClick={() => onNodeClick && onNodeClick(node)}
              onMouseEnter={() => setHoveredNode(node)}
              onMouseLeave={() => setHoveredNode(null)}
            >
              <circle
                r={isSelected ? 10 : 7}
                fill={isSelected ? '#60a5fa' : '#1e293b'}
                stroke={isSelected ? '#fff' : '#3b82f6'}
                strokeWidth={isSelected ? 3 : 2}
              />
              <text
                y={-12}
                textAnchor="middle"
                fill="#e2e8f0"
                fontSize="11"
                fontWeight="600"
                style={{ textShadow: '0 2px 4px rgba(0,0,0,0.8)', pointerEvents: 'none' }}
              >
                {node.name.replace(' Junction', '').replace(' Central', '')}
              </text>
            </g>
          );
        })}
      </svg>

      {/* Tooltip bar on hover */}
      <div style={{
        padding: '8px 16px',
        backgroundColor: '#111827',
        borderTop: '1px solid var(--border-color)',
        fontSize: '0.8rem',
        display: 'flex',
        justifyContent: 'space-between',
        color: 'var(--text-secondary)'
      }}>
        <div>
          {hoveredRoad ? (
            <span>
              Road <strong style={{ color: '#fff' }}>{hoveredRoad.name} ({hoveredRoad.code})</strong> &bull;
              Distance: {hoveredRoad.distanceKm} km &bull;
              Status: <span style={{ color: hoveredRoad.status === 'BLOCKED' ? '#ef4444' : '#10b981', fontWeight: 'bold' }}>{hoveredRoad.status}</span> &bull;
              Risk: {hoveredRoad.riskLevel}
              {onRoadClick && <span style={{ color: 'var(--primary)', marginLeft: '8px' }}>(Click to toggle status)</span>}
            </span>
          ) : hoveredNode ? (
            <span>Town Node: <strong style={{ color: '#fff' }}>{hoveredNode.name}</strong> ({hoveredNode.latitude.toFixed(3)}, {hoveredNode.longitude.toFixed(3)})</span>
          ) : (
            <span>Click any road segment to toggle OPEN/BLOCKED state, or hover over nodes for coordinates</span>
          )}
        </div>
        <div style={{ color: 'var(--text-muted)' }}>
          {nodes.length} Nodes &bull; {roads.length} Roads
        </div>
      </div>
    </div>
  );
};
