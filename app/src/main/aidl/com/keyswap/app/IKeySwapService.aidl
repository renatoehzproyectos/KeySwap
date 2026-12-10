package com.keyswap.app;

interface IKeySwapService {
    void sendKeyEvent(int keyCode) = 1;
    void destroy() = 16777114;
}
