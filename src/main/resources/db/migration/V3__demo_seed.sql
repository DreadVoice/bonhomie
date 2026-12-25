-- DEMO SEED - placeholder data only.
--
-- Every row here is fictional and marked AI_INFERRED with confidence 0.10 so it
-- can never be mistaken for verified data. Replace it with real ingested and
-- human-verified records before any demo. Do NOT ship invented phone numbers:
-- a wrong number sent to someone in crisis is the worst failure this system has.

INSERT INTO organization (id, name, description, website, jurisdiction, verification_status, confidence, source_url)
VALUES
 ('11111111-1111-1111-1111-111111111111', 'Example Council Community Services',
  'PLACEHOLDER organisation standing in for an Open Referral UK council feed.',
  'https://example.org/uk', 'GB-SHR', 'AI_INFERRED', 0.10, 'https://example.org/uk'),
 ('22222222-2222-2222-2222-222222222222', 'Example Metro Shelter Network',
  'PLACEHOLDER organisation standing in for a US municipal open-data shelter listing.',
  'https://example.org/us', 'US-NY', 'AI_INFERRED', 0.10, 'https://example.org/us'),
 ('33333333-3333-3333-3333-333333333333', 'Example State Welfare Office',
  'PLACEHOLDER organisation standing in for an ingested myScheme scheme page.',
  'https://example.org/in', 'IN-MH', 'AI_INFERRED', 0.10, 'https://example.org/in');

INSERT INTO location (id, organization_id, name, latitude, longitude, address_1, city, country, jurisdiction, verification_status, confidence)
VALUES
 ('aaaaaaaa-1111-1111-1111-111111111111', '11111111-1111-1111-1111-111111111111',
  'Example Advice Centre', 52.7069, -2.7527, '1 Example Street', 'Shrewsbury', 'GB', 'GB-SHR', 'AI_INFERRED', 0.10),
 ('aaaaaaaa-2222-2222-2222-222222222222', '22222222-2222-2222-2222-222222222222',
  'Example Night Shelter', 40.7128, -74.0060, '2 Example Avenue', 'New York', 'US', 'US-NY', 'AI_INFERRED', 0.10),
 ('aaaaaaaa-3333-3333-3333-333333333333', '33333333-3333-3333-3333-333333333333',
  'Example Taluka Office', 19.0760, 72.8777, '3 Example Road', 'Mumbai', 'IN', 'IN-MH', 'AI_INFERRED', 0.10);

INSERT INTO service (id, organization_id, name, description, horizon, languages, status, application_process, jurisdiction, verification_status, confidence, source_url, source_excerpt)
VALUES
 ('bbbbbbbb-1111-1111-1111-111111111111', '11111111-1111-1111-1111-111111111111',
  'Emergency Housing Advice (EXAMPLE)',
  'PLACEHOLDER: same-day advice for someone at immediate risk of rough sleeping.',
  'TONIGHT', ARRAY['en'], 'active',
  'PLACEHOLDER: walk in, or call the duty line.',
  'GB-SHR', 'AI_INFERRED', 0.10, 'https://example.org/uk/housing',
  'PLACEHOLDER source sentence that a citation would point at.'),

 ('bbbbbbbb-2222-2222-2222-222222222222', '22222222-2222-2222-2222-222222222222',
  'Overnight Shelter Intake (EXAMPLE)',
  'PLACEHOLDER: bed assignment for single adults, intake from 19:00.',
  'TONIGHT', ARRAY['en','es'], 'active',
  'PLACEHOLDER: arrive at intake, photo ID not required.',
  'US-NY', 'AI_INFERRED', 0.10, 'https://example.org/us/shelter',
  'PLACEHOLDER source sentence that a citation would point at.'),

 ('bbbbbbbb-3333-3333-3333-333333333333', '33333333-3333-3333-3333-333333333333',
  'Food Security Entitlement (EXAMPLE)',
  'PLACEHOLDER: subsidised food grain entitlement for eligible households.',
  'THIS_WEEK', ARRAY['hi','mr','en'], 'active',
  'PLACEHOLDER: apply at the taluka office with proof of residence and income.',
  'IN-MH', 'AI_INFERRED', 0.10, 'https://example.org/in/food',
  'PLACEHOLDER source sentence that a citation would point at.');

INSERT INTO service_at_location (service_id, location_id) VALUES
 ('bbbbbbbb-1111-1111-1111-111111111111', 'aaaaaaaa-1111-1111-1111-111111111111'),
 ('bbbbbbbb-2222-2222-2222-222222222222', 'aaaaaaaa-2222-2222-2222-222222222222'),
 ('bbbbbbbb-3333-3333-3333-333333333333', 'aaaaaaaa-3333-3333-3333-333333333333');

INSERT INTO eligibility_rule (service_id, attribute, operator, value, unit, description, source_excerpt, confidence) VALUES
 ('bbbbbbbb-1111-1111-1111-111111111111', 'residency', 'eq', 'GB-SHR', NULL,
  'PLACEHOLDER: you must have a local connection to the area.', 'PLACEHOLDER clause.', 0.10),
 ('bbbbbbbb-2222-2222-2222-222222222222', 'age', 'gte', '18', 'years',
  'PLACEHOLDER: adults only; families are referred elsewhere.', 'PLACEHOLDER clause.', 0.10),
 ('bbbbbbbb-3333-3333-3333-333333333333', 'income_monthly', 'lt', '10000', 'INR',
  'PLACEHOLDER: household income below the state threshold.', 'PLACEHOLDER clause.', 0.10);

INSERT INTO required_document (service_id, document, description, mandatory, alternatives, source_excerpt) VALUES
 ('bbbbbbbb-3333-3333-3333-333333333333', 'Proof of residence',
  'PLACEHOLDER: utility bill or rent agreement.', TRUE,
  'PLACEHOLDER: a self-declaration may be accepted if you have no fixed address.',
  'PLACEHOLDER clause.'),
 ('bbbbbbbb-3333-3333-3333-333333333333', 'Proof of income',
  'PLACEHOLDER: income certificate or employer letter.', FALSE,
  'PLACEHOLDER: officer discretion applies.', 'PLACEHOLDER clause.');

-- Emergency contacts. Only numbers that are unambiguously correct are seeded.
-- Everything else is deliberately left for a human to verify and fill in.
INSERT INTO emergency_contact (jurisdiction, category, name, number, hours, languages, last_verified_at) VALUES
 ('GB', 'general', 'Emergency services', '999', '24/7', ARRAY['en'], now()),
 ('US', 'general', 'Emergency services', '911', '24/7', ARRAY['en'], now()),
 ('IN', 'general', 'Emergency services', '112', '24/7', ARRAY['hi','en'], now());

INSERT INTO emergency_contact (jurisdiction, category, name, number, hours, languages) VALUES
 ('GB', 'suicide',           'VERIFY BEFORE USE', NULL, NULL, ARRAY['en']),
 ('GB', 'domestic_violence', 'VERIFY BEFORE USE', NULL, NULL, ARRAY['en']),
 ('US', 'suicide',           'VERIFY BEFORE USE', NULL, NULL, ARRAY['en']),
 ('US', 'domestic_violence', 'VERIFY BEFORE USE', NULL, NULL, ARRAY['en']),
 ('IN', 'suicide',           'VERIFY BEFORE USE', NULL, NULL, ARRAY['hi','en']),
 ('IN', 'domestic_violence', 'VERIFY BEFORE USE', NULL, NULL, ARRAY['hi','en']);
