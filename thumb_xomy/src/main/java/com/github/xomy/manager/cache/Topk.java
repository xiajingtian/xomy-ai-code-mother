package com.github.xomy.manager.cache;

import java.util.List;
import java.util.concurrent.BlockingQueue;

public interface Topk {
    AddResult add(String key,int increment);
    List<Item> list();
    BlockingQueue<Item> expelled();
    void fading();
    long total();
 }
