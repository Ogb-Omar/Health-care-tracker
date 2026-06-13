package com.example.ui.screens

object MapHtmlBuilder {
    fun build(): String {
        return """
            <!DOCTYPE html>
            <html>
            <head>
                <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no" />
                <link rel="stylesheet" href="https://unpkg.com/leaflet@1.9.4/dist/leaflet.css" />
                <script src="https://unpkg.com/leaflet@1.9.4/dist/leaflet.js"></script>
                <style>
                    body, html, #map {
                        margin: 0;
                        padding: 0;
                        width: 100%;
                        height: 100%;
                        background-color: #f7fafc;
                        font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, Helvetica, Arial, sans-serif;
                    }
                    .leaflet-popup-content-wrapper {
                        border-radius: 12px;
                        box-shadow: 0 4px 20px rgba(0,0,0,0.15);
                        padding: 4px;
                    }
                    .leaflet-popup-content {
                        margin: 12px;
                        line-height: 1.4;
                        font-size: 13px;
                    }
                    .popup-header {
                        font-weight: bold;
                        font-size: 14px;
                        margin-bottom: 6px;
                        color: #1a202c;
                        border-bottom: 1px solid #edf2f7;
                        padding-bottom: 4px;
                    }
                    .popup-badge {
                        display: inline-block;
                        padding: 2px 6px;
                        font-size: 10px;
                        font-weight: bold;
                        border-radius: 4px;
                        text-transform: uppercase;
                        margin-bottom: 6px;
                    }
                    .badge-patient { background-color: #fed7d7; color: #9b2c2c; }
                    .badge-pharmacy { background-color: #c6f6d5; color: #22543d; }
                    .badge-clinic { background-color: #e2e8f0; color: #4a5568; }
                    .badge-hospital { background-color: #feebc8; color: #7b341e; }
                    .badge-center { background-color: #e9d8fd; color: #553c9a; }
                    
                    .vital-row {
                        display: flex;
                        justify-content: space-between;
                        margin: 2px 0;
                        color: #4a5568;
                    }
                    .vital-val {
                        font-weight: 600;
                    }
                    
                    /* Custom icons using standard markers filled dynamically */
                    .custom-marker {
                        display: flex;
                        justify-content: center;
                        align-items: center;
                    }
                    .icon-bg {
                        width: 32px;
                        height: 32px;
                        border-radius: 50%;
                        border: 2px solid white;
                        display: flex;
                        justify-content: center;
                        align-items: center;
                        box-shadow: 0 4px 8px rgba(0,0,0,0.25);
                    }
                </style>
            </head>
            <body>
                <div id="map"></div>
                <script>
                    // Initialize Map centered on San Francisco City Hall
                    var map = L.map('map', {
                        zoomControl: false
                    }).setView([37.7749, -122.4194], 13);
                    
                    // Add modern subtle zoom controls to bottom-right
                    L.control.zoom({
                        position: 'bottomright'
                    }).addTo(map);

                    // OpenStreetMap tiles
                    L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
                        maxZoom: 19,
                        attribution: '&copy; OpenStreetMap contributors'
                    }).addTo(map);

                    var userMarker = null;
                    var patientMarkers = {};
                    var centerMarkers = {};
                    
                    // GPS user pulse icon
                    var pulseIcon = L.divIcon({
                        className: 'custom-marker',
                        html: '<div style="width: 18px; height: 18px; border-radius: 50%; background: #4285F4; border: 3px solid #FFF; box-shadow: 0 0 10px rgba(66,133,244,0.6); animation: pulse 1.5s infinite;"></div>',
                        iconSize: [24, 24]
                    });

                    // Update User GPS Location on map
                    function updateUserLocation(lat, lon, accuracy) {
                        var pos = [lat, lon];
                        if (userMarker) {
                            userMarker.setLatLng(pos);
                        } else {
                            userMarker = L.marker(pos, { icon: pulseIcon }).addTo(map);
                            userMarker.bindPopup("<b>Your GPS Location</b>").openPopup();
                        }
                    }

                    // Generate distinct SVGs for markers based on type
                    function getMarkerHtml(color, character) {
                        return '<div class="icon-bg" style="background-color: ' + color + ';">' +
                               '<span style="color: white; font-weight: bold; font-size: 14px;">' + character + '</span>' +
                               '</div>';
                    }

                    // Plot patient markers
                    function plotPatients(patients) {
                        // Clear old patient markers
                        for (var id in patientMarkers) {
                            map.removeLayer(patientMarkers[id]);
                        }
                        patientMarkers = {};

                        patients.forEach(function(patient) {
                            var icon = L.divIcon({
                                className: 'custom-marker',
                                html: getMarkerHtml('#E53E3E', '👤'),
                                iconSize: [36, 36]
                            });

                            var popupContent = 
                                '<div class="popup-badge badge-patient">Patient Record</div>' +
                                '<div class="popup-header">' + patient.name + '</div>' +
                                '<div><b>ID:</b> ' + patient.identifier + '</div>' +
                                '<div><b>Vitals summary:</b></div>' +
                                '<div class="vital-row"><span>Blood Pressure:</span><span class="vital-val">' + patient.vitals + '</span></div>' +
                                '<div class="vital-row"><span>Heart Rate:</span><span class="vital-val">' + patient.heartRate + ' bpm</span></div>' +
                                '<div class="vital-row"><span>Blood Sugar:</span><span class="vital-val">' + patient.bloodSugar + ' mg/dL</span></div>' +
                                '<div class="vital-row"><span>SpO2:</span><span class="vital-val">' + patient.oxygenSaturation + '%</span></div>' +
                                '<div><b>Conditions:</b> <span style="font-style: italic;">' + patient.conditions + '</span></div>' +
                                '<button onclick="AndroidInterface.onMarkerClicked(\'patient\', ' + patient.id + ')" style="margin-top:8px; width:100%; border:none; background-color:#3182ce; color:white; padding:5px 8px; border-radius:6px; font-weight:bold; font-size:11px; cursor:pointer;">Open Patient EHR</button>';

                            var marker = L.marker([patient.latitude, patient.longitude], { icon: icon })
                                .bindPopup(popupContent);
                                
                            marker.on('click', function() {
                                AndroidInterface.onElementSelected('patient', patient.id);
                            });

                            marker.addTo(map);
                            patientMarkers[patient.id] = marker;
                        });
                    }

                    // Plot health centers / pharmacies markers
                    function plotCenters(centers) {
                        // Clear old center markers
                        for (var id in centerMarkers) {
                            map.removeLayer(centerMarkers[id]);
                        }
                        centerMarkers = {};

                        centers.forEach(function(center) {
                            // Assign icon colors & labels
                            var color = '#38A169'; // Pharmacy = green
                            var char = '💊';
                            var badgeClass = 'badge-pharmacy';
                            
                            if (center.type === 'Hospital') {
                                color = '#DD6B20'; // Hospital = Orange
                                char = '🏥';
                                badgeClass = 'badge-hospital';
                            } else if (center.type === 'Clinic' || center.type === 'Urgent Care') {
                                color = '#3182CE'; // Clinic = Blue
                                char = '🩺';
                                badgeClass = 'badge-clinic';
                            } else if (center.type === 'Health Center') {
                                color = '#805AD5'; // Health Center = Purple
                                char = '➕';
                                badgeClass = 'badge-center';
                            }

                            var icon = L.divIcon({
                                className: 'custom-marker',
                                html: getMarkerHtml(color, char),
                                iconSize: [36, 36]
                            });

                            var popupContent = 
                                '<div class="popup-badge ' + badgeClass + '">' + center.type + '</div>' +
                                '<div class="popup-header">' + center.name + '</div>' +
                                '<div><b>Address:</b> ' + center.address + '</div>' +
                                '<div><b>Phone:</b> ' + center.phone + '</div>' +
                                '<div><b>Hours:</b> ' + center.operatingHours + '</div>' +
                                '<div style="margin-top:4px; font-size:11px; color:#4a5568;"><b>Services:</b> ' + center.servicesOffered + '</div>';

                            var marker = L.marker([center.latitude, center.longitude], { icon: icon })
                                .bindPopup(popupContent);

                            marker.on('click', function() {
                                AndroidInterface.onElementSelected('center', center.id);
                            });

                            marker.addTo(map);
                            centerMarkers[center.id] = marker;
                        });
                    }

                    // Fly smoothly to target coordinates
                    funFlyTo = function(lat, lon, zoom) {
                        map.flyTo([lat, lon], zoom || 16, {
                            animate: true,
                            duration: 1.5
                        });
                    };

                    // Function to trigger click popup programmatically
                    function openMarkerPopup(type, id) {
                        if (type === 'patient' && patientMarkers[id]) {
                            var m = patientMarkers[id];
                            m.openPopup();
                            map.setView(m.getLatLng(), 15);
                        } else if (type === 'center' && centerMarkers[id]) {
                            var m = centerMarkers[id];
                            m.openPopup();
                            map.setView(m.getLatLng(), 15);
                        }
                    }
                    
                    // Force a pulse style animation in css keyframes
                    var style = document.createElement('style');
                    style.type = 'text/css';
                    style.innerHTML = '@keyframes pulse { 0% { transform: scale(0.95); opacity: 1; } 50% { transform: scale(1.1); opacity: 0.8; } 100% { transform: scale(0.95); opacity: 1; } }';
                    document.getElementsByTagName('head')[0].appendChild(style);
                </script>
            </body>
            </html>
        """.trimIndent()
    }
}
