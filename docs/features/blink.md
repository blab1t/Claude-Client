# Blink

Blink buffers inbound packets, outbound packets, or both, and releases them in order when disabled. It automatically turns off after its configured duration.

Real Time Render lets remote entity movement, equipment, head look, spawn/despawn, and block updates pass through during inbound buffering. The remote-player outlines stay at their positions from activation. Show initial position marks the local player's activation position.

The disable conditions can release the buffer on entity attack, block interaction, or block digging. The module uses ClaudeClient's existing Netty channel and Forge event lifecycle.
