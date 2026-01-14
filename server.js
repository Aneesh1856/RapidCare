const express = require('express');
const bodyParser = require('body-parser');
const twilio = require('twilio');

const app = express();
app.use(bodyParser.json());

// --- CONFIGURATION ---
const ACCOUNT_SID = process.env.TWILIO_ACCOUNT_SID;
const AUTH_TOKEN = process.env.TWILIO_AUTH_TOKEN;
const TWILIO_PHONE = '+17179707491';

const client = twilio(ACCOUNT_SID, AUTH_TOKEN);

// Endpoint called by Android App
app.post('/emergency-call', (req, res) => {
    const { patientName, condition, medicalHistory, targetNumber } = req.body;

    console.log(`[ALERT] Received Emergency for ${patientName}: ${condition}`);

    // Construct the TwiML (The Script the AI Speaks)
    const voiceMessage = `
        <Response>
            <Say voice="alice" language="en-US">
                Emergency Alert. 
                Patient Name: ${patientName}.
                Reported Condition: ${condition}.
                Medical History: ${medicalHistory}.
                Please dispatch assistance immediately.
                Location coordinates have been sent via SMS.
            </Say>
        </Response>
    `;

    // Make the Call
    client.calls
        .create({
            twiml: voiceMessage,
            to: targetNumber || '+919867531323', // Default to friend's number
            from: TWILIO_PHONE
        })
        .then(call => {
            console.log(`[SUCCESS] Call Initiated: ${call.sid}`);
            res.status(200).json({ success: true, callSid: call.sid });
        })
        .catch(err => {
            console.error('[ERROR] Twilio Failed:', err);
            res.status(500).json({ success: false, error: err.message });
        });
});

const PORT = 3000;
app.listen(PORT, () => {
    console.log(`HEALTH PASSPORT SERVER running on port ${PORT}`);
    console.log('Ensure this computer and the phone are on the SAME WiFi.');
    console.log(`Use your laptop's IP address in the Android App.`);
});
