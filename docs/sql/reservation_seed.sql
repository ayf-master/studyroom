USE reservation_db;

INSERT INTO classroom (id, name, capacity, latitude, longitude, radius_meters, status)
VALUES (1, 'A101 智慧教室', 50, 30.2300000, 120.1400000, 120, 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    capacity = VALUES(capacity),
    latitude = VALUES(latitude),
    longitude = VALUES(longitude),
    radius_meters = VALUES(radius_meters),
    status = VALUES(status);

INSERT INTO seat (id, classroom_id, seat_no, status)
VALUES
    (101, 1, 'A-01', 1),
    (102, 1, 'A-02', 1),
    (103, 1, 'A-03', 1)
ON DUPLICATE KEY UPDATE
    seat_no = VALUES(seat_no),
    status = VALUES(status);
