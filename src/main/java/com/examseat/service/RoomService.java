package com.examseat.service;

import com.examseat.model.Room;
import com.examseat.repository.RoomRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class RoomService {

    @Autowired
    private RoomRepository roomRepository;

    public List<Room> getAllRooms() {
        return roomRepository.findAll();
    }

    public Room addRoom(Room room) {
        if (roomRepository.existsByCode(room.getCode())) {
            throw new IllegalArgumentException("Room code " + room.getCode() + " already exists.");
        }
        if (room.getRoomRows() == null || room.getRoomRows() <= 0) {
            room.setRoomRows(5);
        }
        if (room.getRoomCols() == null || room.getRoomCols() <= 0) {
            room.setRoomCols(6);
        }
        room.setCapacity(room.getRoomRows() * room.getRoomCols());
        return roomRepository.save(room);
    }

    public void deleteRoom(Long id) {
        roomRepository.deleteById(id);
    }

    public void clearAllRooms() {
        roomRepository.deleteAll();
    }
}
