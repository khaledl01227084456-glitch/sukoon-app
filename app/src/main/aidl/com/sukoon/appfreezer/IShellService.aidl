package com.sukoon.appfreezer;

interface IShellService {
    String exec(String command) = 1;
    void destroy() = 16777114;
}
