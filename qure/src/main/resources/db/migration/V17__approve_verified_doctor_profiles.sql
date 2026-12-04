UPDATE doctor_profiles AS profile
SET profile_status = 'APPROVED',
    updated_at = CURRENT_TIMESTAMP
FROM users AS account
WHERE account.id = profile.user_id
  AND account.role = 'DOCTOR'
  AND account.email_verified = TRUE;
