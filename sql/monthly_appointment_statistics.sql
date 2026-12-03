-- Monthly appointment count for a selected calendar year.
-- Run this script in the MySQL CLI after the application has created the appointments table.

DROP PROCEDURE IF EXISTS GetMonthlyAppointmentStatistics;

DELIMITER $$
CREATE PROCEDURE GetMonthlyAppointmentStatistics(IN report_year INT)
BEGIN
    SELECT
        MONTH(appointment_time) AS month_number,
        DATE_FORMAT(appointment_time, '%M') AS month_name,
        COUNT(*) AS total_appointments
    FROM appointments
    WHERE YEAR(appointment_time) = report_year
    GROUP BY MONTH(appointment_time), DATE_FORMAT(appointment_time, '%M')
    ORDER BY month_number;
END$$
DELIMITER ;

-- Example:
-- CALL GetMonthlyAppointmentStatistics(2026);
