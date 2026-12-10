package com.keyswap.app;

interface IKeySwapService {
    void sendKeyEvent(int keyCode);
    void destroy() = 16777114;
}
