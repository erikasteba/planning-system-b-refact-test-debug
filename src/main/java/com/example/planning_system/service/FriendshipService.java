package com.example.planning_system.service;

import com.example.planning_system.enums.FriendshipStatus;
import com.example.planning_system.exceptions.FriendshipException;
import com.example.planning_system.models.Friendship;
import com.example.planning_system.models.User;
import com.example.planning_system.repositories.FriendshipRepository;
import com.example.planning_system.repositories.UserRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class FriendshipService {

    private final FriendshipRepository friendshipRepository;
    private final UserRepository userRepository;

    public FriendshipService(FriendshipRepository friendshipRepository,
                             UserRepository userRepository) {
        this.friendshipRepository = friendshipRepository;
        this.userRepository = userRepository;
    }

    private static final String USER_NOT_FOUND_MESSAGE = "User with ID %d not found.";

    Friendship findPendingFriendRequest(Long senderId, Long receiverId) {
        User sender = userRepository.findById(senderId).orElseThrow(() -> new EntityNotFoundException(USER_NOT_FOUND_MESSAGE));
        User receiver = userRepository.findById(receiverId).orElseThrow(() -> new EntityNotFoundException(USER_NOT_FOUND_MESSAGE));;

        return friendshipRepository
                .findByUser1AndUser2AndStatus(sender, receiver, FriendshipStatus.PENDING)
                .orElseThrow(() -> new FriendshipException("Pending friend request not found."));
    }

    public void sendFriendRequest(Long senderId, Long receiverId) {


        User sender = userRepository.findById(senderId).orElseThrow(() -> new EntityNotFoundException(USER_NOT_FOUND_MESSAGE));
        User receiver = userRepository.findById(receiverId).orElseThrow(() -> new EntityNotFoundException(USER_NOT_FOUND_MESSAGE));

        validateFriendshipDoesNotExist(sender, receiver);

        Friendship friendship = Friendship.builder()
                .user1(sender)
                .user2(receiver)
                .status(FriendshipStatus.PENDING)
                .createdAt(LocalDateTime.now())
                .build();

        friendshipRepository.save(friendship);
    }

    private void validateFriendshipDoesNotExist(User sender, User receiver) {
        boolean friendshipExists = friendshipRepository.existsByUser1AndUser2(sender, receiver)
                        || friendshipRepository.existsByUser1AndUser2(receiver, sender);
        if (friendshipExists) {
            throw new FriendshipException("Friend request already exists.");
        }
    }

    public List<User> listFriends(Long userId) {
        User user = userRepository.findById(userId).orElseThrow(() -> new EntityNotFoundException("User with ID " + userId + " not found."));

        return friendshipRepository.findByUser1OrUser2(user, user)
                .stream()
                .filter(friendship -> friendship.getStatus() == FriendshipStatus.ACCEPTED)
                .map(friendship -> getOtherUser(friendship, user))
                .toList();
    }

    private User getOtherUser(Friendship friendship, User user) {
        if (friendship.getUser1().equals(user)) {
            return friendship.getUser2();
        }

        return friendship.getUser1();
    }

    public List<Long> listFriendIds(Long userId) {
        return listFriends(userId)
                .stream()
                .map(User::getId)
                .toList();
    }

    public void acceptFriendRequest(Long senderId, Long receiverId) {
        Friendship friendship = findPendingFriendRequest(senderId, receiverId);

        friendship.setStatus(FriendshipStatus.ACCEPTED);

        friendshipRepository.save(friendship);
    }


    public void declineFriendRequest(Long senderId, Long receiverId) {
        Friendship friendship = findPendingFriendRequest(senderId, receiverId);

        friendship.setStatus(FriendshipStatus.DECLINED);

        friendshipRepository.save(friendship);
    }


}
