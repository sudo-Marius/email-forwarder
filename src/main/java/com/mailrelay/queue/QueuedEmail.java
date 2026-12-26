package com.mailrelay.queue;

public record QueuedEmail(String sender, String destination, byte[] data) {}
