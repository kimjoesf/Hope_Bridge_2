INSERT OR IGNORE INTO users (id, full_name, email, password_hash, role, phone, preferred_channel, active, created_at) VALUES
(1, 'System Admin', 'admin@hopebridge.org', '65536:YWRtaW4tc2VlZC1zYWx0MQ==:bnn4CHN3mNyj+QZHJEW6+yZ+LnQLTVBD5zgk9WMY3eo=', 'ADMIN', NULL, 'EMAIL', 1, strftime('%Y-%m-%dT%H:%M:%S', 'now')),
(2, 'Demo Donor', 'donor@hopebridge.org', '65536:ZG9ub3Itc2VlZC1zYWx0MQ==:Zib/Xd3hIoV64S/kRQJylWJ04JLO/Y9B5MgXuTBk0Co=', 'DONOR', NULL, 'EMAIL', 1, strftime('%Y-%m-%dT%H:%M:%S', 'now')),
(3, 'Demo Volunteer', 'volunteer@hopebridge.org', '65536:dm9sLXNlZWQtc2FsdDAx:kR5C0YzPVpYn/9wPfCY0qBzTHjXIDetAP+8lWEqjVuE=', 'VOLUNTEER', NULL, 'SMS', 1, strftime('%Y-%m-%dT%H:%M:%S', 'now')),
(4, 'Demo Beneficiary', 'beneficiary@hopebridge.org', '65536:YmVuZWYtc2VlZC1zYWx0:uU6h4Q9z5Cw4L9kUCmQ6ayB+TmC5diz4vIOGfdu3o4A=', 'BENEFICIARY', NULL, 'EMAIL', 1, strftime('%Y-%m-%dT%H:%M:%S', 'now'));

INSERT OR IGNORE INTO donation_categories (id, name, description, active) VALUES
(1, 'Food Security', 'Meals and food parcels for families in need.', 1),
(2, 'Education', 'School materials, tutoring, and scholarships.', 1),
(3, 'Healthcare', 'Medicine, clinics, and health support.', 1),
(4, 'Emergency Relief', 'Urgent support after disasters or crises.', 1);

INSERT OR IGNORE INTO skills (id, name, description, active) VALUES
(1, 'Teaching', 'Tutoring and educational support.', 1),
(2, 'First Aid', 'Basic medical assistance.', 1),
(3, 'Driving', 'Transporting people or goods.', 1),
(4, 'Event Setup', 'Preparing venues and equipment.', 1),
(5, 'Cooking', 'Preparing and serving meals.', 1);

INSERT OR IGNORE INTO availability_slots (id, name, description, active) VALUES
(1, 'Weekday Mornings', 'Monday to Friday mornings.', 1),
(2, 'Weekday Evenings', 'Monday to Friday evenings.', 1),
(3, 'Weekends', 'Saturday and Sunday.', 1);

INSERT OR IGNORE INTO event_categories (id, name, description, active) VALUES
(1, 'Fundraiser', 'Events that raise money.', 1),
(2, 'Workshop', 'Training or educational sessions.', 1),
(3, 'Outreach', 'Community outreach programs.', 1),
(4, 'Community Drive', 'Collection and distribution activities.', 1);

INSERT OR IGNORE INTO beneficiary_needs (id, name, description, active) VALUES
(1, 'Food Assistance', 'Regular meals or food parcels.', 1),
(2, 'Education Support', 'School supplies or tuition support.', 1),
(3, 'Medical Support', 'Medicine or treatment assistance.', 1),
(4, 'Shelter Support', 'Housing or emergency shelter assistance.', 1);

INSERT OR IGNORE INTO module_settings (module_name, enabled) VALUES
('DONATIONS', 1),
('EVENTS', 1),
('VOLUNTEERS', 1),
('BENEFICIARIES', 1),
('COMMUNICATION', 1);

INSERT OR IGNORE INTO volunteer_profiles (user_id, notes) VALUES
(3, 'Demo volunteer profile');

INSERT OR IGNORE INTO volunteer_profile_skills (user_id, skill_id) VALUES
(3, 1),
(3, 4);

INSERT OR IGNORE INTO volunteer_profile_availability (user_id, slot_id) VALUES
(3, 3);

INSERT OR IGNORE INTO beneficiary_profiles (user_id, need_id, status, notes) VALUES
(4, 1, 'ASSESSED', 'Demo beneficiary profile');

INSERT OR IGNORE INTO events (id, title, description, category_id, location, starts_at, capacity, lifecycle_status, created_by, created_at, updated_at) VALUES
(1, 'Community Orientation', 'Introduction event for donors, volunteers, and beneficiaries.', 3, 'HopeBridge Community Center', strftime('%Y-%m-%dT%H:%M:%S', 'now', '+7 days'), 30, 'PUBLISHED', 1, strftime('%Y-%m-%dT%H:%M:%S', 'now'), NULL);
