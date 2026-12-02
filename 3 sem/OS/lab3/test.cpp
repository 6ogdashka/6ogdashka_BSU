#include <cstdlib>
#include <mutex>
#include <thread>
#define TESTING
#include "main.cpp"
#include <gtest/gtest.h>

TEST(Lab3Test, InitializationAndZeroFill) {
    int size = 10;
    int count = 2;
    std::vector<int> vec(size, 0);
    std::vector<CurrentAction> actions(count + 1, CurrentAction::WORK);
    
    ThreadsData data(vec, actions, count);

    EXPECT_EQ(data.vec.size(), size);
    for (int val : data.vec) {
        EXPECT_EQ(val, 0);
    }
    EXPECT_EQ(data.sem_resume.size(), count + 1);
}

TEST(Lab3Test, CheckAllThreadsEndWork) {
    int size = 5;
    int count = 2;
    std::vector<int> vec(size, 0);
    std::vector<CurrentAction> actions(count + 1, CurrentAction::WORK);
    
    ThreadsData data(vec, actions, count);

    EXPECT_FALSE(IsAllThreadEndWork(data, count));

    data.Action[1] = CurrentAction::END_WORK;
    data.Action[2] = CurrentAction::END_WORK;

    EXPECT_TRUE(IsAllThreadEndWork(data, count));
}

TEST(Lab3Test, CorrectWork) {
    int size = 10;
    int marker_count = 3;
    std::vector<int> vec(size, 0);
    std::vector<CurrentAction> actions(marker_count + 1, CurrentAction::WORK);
    ThreadsData data(vec, actions, marker_count);
    std::vector<std::thread> threads;

    for (int i = 1; i <= marker_count; i++) {
        threads.emplace_back(marker, std::ref(data), i);
    }
    data.start = true;

    while (!IsAllThreadEndWork(data, marker_count)) {
        while (!IsAllThreadWaitToPermission(data, marker_count)) {
            std::this_thread::yield();
        }

        int order = rand() % marker_count + 1;

        {
            std::lock_guard<std::mutex> lock(data.mtx);
            if (data.Action[order] != CurrentAction::END_WORK) {
                data.sem_resume[order]->release();
            }
            data.Action[order] = CurrentAction::END_WORK;
        }

        {
            std::lock_guard<std::mutex> lock(data.mtx);
            for (int i = 1; i <= marker_count; ++i) {
                if (data.Action[i] != CurrentAction::END_WORK) {
                    data.Action[i] = CurrentAction::WORK;
                }
            }
        }

        {
            std::lock_guard<std::mutex> lock(data.mtx);
            for (int i = 1; i <= marker_count; ++i) {
                if (i != order && data.Action[i] != CurrentAction::END_WORK) {
                    data.sem_resume[i]->release();
                }
            }
        }
    }

    for (auto& t : threads) {
        t.join();
    }

    for (int v : data.vec) {
        EXPECT_EQ(v, 0);
    }
}