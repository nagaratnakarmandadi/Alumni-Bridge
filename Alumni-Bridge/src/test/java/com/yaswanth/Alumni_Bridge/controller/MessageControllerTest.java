package com.yaswanth.Alumni_Bridge.controller;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.ui.ConcurrentModel;
import org.springframework.ui.Model;

import com.yaswanth.Alumni_Bridge.dto.ConversationSummary;
import com.yaswanth.Alumni_Bridge.entity.Message;
import com.yaswanth.Alumni_Bridge.entity.User;
import com.yaswanth.Alumni_Bridge.service.MessageService;
import com.yaswanth.Alumni_Bridge.service.UserService;
import com.yaswanth.Alumni_Bridge.service.ratelimit.RateLimiterService;

@ExtendWith(MockitoExtension.class)
public class MessageControllerTest {

    @Mock
    private MessageService msgService;

    @Mock
    private UserService userService;

    @Mock
    private RateLimiterService rateLimiterService;

    @InjectMocks
    private MessageController messageController;

    private User sender;
    private User receiver;
    private Message sampleMessage;

    @BeforeEach
    void setUp() {
        sender = new User();
        sender.setId(10L);
        sender.setName("Alice");

        receiver = new User();
        receiver.setId(20L);
        receiver.setName("Bob");

        sampleMessage = new Message();
        sampleMessage.setId(100L);
        sampleMessage.setSender(sender);
        sampleMessage.setReceiver(receiver);
        sampleMessage.setContent("Hello Bob!");
        sampleMessage.setTimestamp(LocalDateTime.now());
        sampleMessage.setSeen(false);
    }

    @Test
    @DisplayName("Inbox renders recent conversations for logged-in user")
    void testInbox() {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("loggedUser", sender);
        Model model = new ConcurrentModel();

        when(msgService.getRecentConversations(sender)).thenReturn(Collections.emptyList());

        String view = messageController.inbox(model, session);
        assertEquals("messages", view);
        assertNotNull(model.getAttribute("conversations"));
    }

    @Test
    @DisplayName("Chat view marks messages as seen and displays conversation")
    void testChatViewSuccess() {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("loggedUser", sender);
        Model model = new ConcurrentModel();

        when(userService.getUserById(20L)).thenReturn(receiver);
        when(msgService.getConversation(sender, receiver)).thenReturn(List.of(sampleMessage));

        String view = messageController.chat(20L, model, session);

        assertEquals("chat", view);
        verify(msgService, times(1)).markAsSeen(sender, receiver);
        assertEquals(receiver, model.getAttribute("receiver"));
    }

    @Test
    @DisplayName("Chat view prevents self-chat and redirects to /messages")
    void testChatSelfPrevented() {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("loggedUser", sender);
        Model model = new ConcurrentModel();

        when(userService.getUserById(10L)).thenReturn(sender);

        String view = messageController.chat(10L, model, session);
        assertEquals("redirect:/messages", view);
    }

    @Test
    @DisplayName("sendMessageApi succeeds and returns MessageResponseDto")
    void testSendMessageApiSuccess() {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("loggedUser", sender);
        MockHttpServletRequest request = new MockHttpServletRequest();

        when(rateLimiterService.isMessageRateLimited(eq(10L), anyString())).thenReturn(false);
        when(userService.getUserById(20L)).thenReturn(receiver);
        when(msgService.sendMessage(sender, receiver, "Hello Bob!")).thenReturn(sampleMessage);

        ResponseEntity<?> response = messageController.sendMessageApi(20L, "Hello Bob!", request, session);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
    }

    @Test
    @DisplayName("sendMessageApi rejects unauthenticated requests with 401 Unauthorized")
    void testSendMessageApiUnauthenticated() {
        MockHttpSession session = new MockHttpSession(); // No loggedUser
        MockHttpServletRequest request = new MockHttpServletRequest();

        ResponseEntity<?> response = messageController.sendMessageApi(20L, "Hello", request, session);
        assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());
    }

    @Test
    @DisplayName("sendMessageApi rejects empty content with 400 Bad Request")
    void testSendMessageApiEmptyContent() {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("loggedUser", sender);
        MockHttpServletRequest request = new MockHttpServletRequest();

        ResponseEntity<?> response = messageController.sendMessageApi(20L, "   ", request, session);
        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
    }

    @Test
    @DisplayName("sendMessageApi rejects self-messaging with 400 Bad Request")
    void testSendMessageApiSelfMessaging() {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("loggedUser", sender);
        MockHttpServletRequest request = new MockHttpServletRequest();

        ResponseEntity<?> response = messageController.sendMessageApi(10L, "Hello self", request, session);
        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
    }

    @Test
    @DisplayName("sendMessageApi enforces rate limits and returns 429 Too Many Requests")
    void testSendMessageApiRateLimited() {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("loggedUser", sender);
        MockHttpServletRequest request = new MockHttpServletRequest();

        when(rateLimiterService.isMessageRateLimited(eq(10L), anyString())).thenReturn(true);

        ResponseEntity<?> response = messageController.sendMessageApi(20L, "Spam message", request, session);
        assertEquals(HttpStatus.TOO_MANY_REQUESTS, response.getStatusCode());
        verify(msgService, never()).sendMessage(any(), any(), any());
    }

    @Test
    @DisplayName("getConversationApi returns JSON conversation list")
    void testGetConversationApi() {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("loggedUser", sender);

        when(userService.getUserById(20L)).thenReturn(receiver);
        when(msgService.getConversation(sender, receiver)).thenReturn(List.of(sampleMessage));

        ResponseEntity<?> response = messageController.getConversationApi(20L, session);
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertTrue(response.getBody() instanceof List);
    }
}
