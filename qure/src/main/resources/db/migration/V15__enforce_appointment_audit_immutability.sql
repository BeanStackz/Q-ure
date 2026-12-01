CREATE OR REPLACE FUNCTION prevent_appointment_audit_modification()
RETURNS TRIGGER AS $$
BEGIN
    RAISE EXCEPTION
        'Appointment audit logs are immutable. UPDATE and DELETE are not allowed.';
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_prevent_appointment_audit_update
BEFORE UPDATE ON appointment_audit_logs
FOR EACH ROW
EXECUTE FUNCTION prevent_appointment_audit_modification();

CREATE TRIGGER trg_prevent_appointment_audit_delete
BEFORE DELETE ON appointment_audit_logs
FOR EACH ROW
EXECUTE FUNCTION prevent_appointment_audit_modification();