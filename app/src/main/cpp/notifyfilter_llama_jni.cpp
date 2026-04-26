#include <jni.h>
#include <llama.h>

#include <mutex>
#include <string>
#include <vector>

namespace {

std::mutex g_mutex;
llama_model * g_model = nullptr;
std::string g_model_path;
bool g_backend_initialized = false;

bool ensure_backend() {
    if (g_backend_initialized) {
        return true;
    }
    llama_backend_init();
    g_backend_initialized = true;
    return true;
}

bool ensure_model(const std::string & model_path) {
    if (g_model != nullptr && g_model_path == model_path) {
        return true;
    }

    if (g_model != nullptr) {
        llama_model_free(g_model);
        g_model = nullptr;
        g_model_path.clear();
    }

    llama_model_params model_params = llama_model_default_params();
    model_params.n_gpu_layers = 0;
    g_model = llama_model_load_from_file(model_path.c_str(), model_params);
    if (g_model == nullptr) {
        return false;
    }
    g_model_path = model_path;
    return true;
}

std::string run_inference(
        const std::string & prompt,
        int max_output_tokens,
        int threads
) {
    if (g_model == nullptr) {
        return "";
    }

    const llama_vocab * vocab = llama_model_get_vocab(g_model);
    if (vocab == nullptr) {
        return "";
    }

    int n_prompt = -llama_tokenize(vocab, prompt.c_str(), (int32_t) prompt.size(), nullptr, 0, true, true);
    if (n_prompt <= 0) {
        return "";
    }

    std::vector<llama_token> prompt_tokens((size_t) n_prompt);
    if (llama_tokenize(vocab, prompt.c_str(), (int32_t) prompt.size(), prompt_tokens.data(), n_prompt, true, true) < 0) {
        return "";
    }

    llama_context_params ctx_params = llama_context_default_params();
    int safe_max_output_tokens = max_output_tokens <= 0 ? 64 : max_output_tokens;
    ctx_params.n_ctx = n_prompt + safe_max_output_tokens + 16;
    ctx_params.n_batch = n_prompt;
    ctx_params.n_threads = threads > 0 ? threads : 2;
    ctx_params.n_threads_batch = threads > 0 ? threads : 2;
    ctx_params.no_perf = true;

    llama_context * ctx = llama_init_from_model(g_model, ctx_params);
    if (ctx == nullptr) {
        return "";
    }

    auto sparams = llama_sampler_chain_default_params();
    sparams.no_perf = true;
    llama_sampler * sampler = llama_sampler_chain_init(sparams);
    llama_sampler_chain_add(sampler, llama_sampler_init_greedy());

    llama_batch batch = llama_batch_get_one(prompt_tokens.data(), n_prompt);
    std::string output;

    for (int n_pos = 0; n_pos + batch.n_tokens < n_prompt + safe_max_output_tokens; ) {
        if (llama_decode(ctx, batch) != 0) {
            output.clear();
            break;
        }
        n_pos += batch.n_tokens;

        llama_token token_id = llama_sampler_sample(sampler, ctx, -1);
        if (llama_vocab_is_eog(vocab, token_id)) {
            break;
        }

        char piece_buf[256];
        int piece_size = llama_token_to_piece(vocab, token_id, piece_buf, sizeof(piece_buf), 0, true);
        if (piece_size < 0) {
            output.clear();
            break;
        }
        output.append(piece_buf, (size_t) piece_size);
        const std::size_t open = output.find('{');
        if (open != std::string::npos) {
            const std::size_t close = output.find('}', open);
            if (close != std::string::npos) {
                output = output.substr(open, close - open + 1);
                break;
            }
        }
        batch = llama_batch_get_one(&token_id, 1);
    }

    llama_sampler_free(sampler);
    llama_free(ctx);
    return output;
}

std::string get_utf_chars(JNIEnv * env, jstring value) {
    if (value == nullptr) {
        return "";
    }
    const char * ptr = env->GetStringUTFChars(value, nullptr);
    if (ptr == nullptr) {
        return "";
    }
    std::string out(ptr);
    env->ReleaseStringUTFChars(value, ptr);
    return out;
}

} // namespace

extern "C"
JNIEXPORT jstring JNICALL
Java_com_example_notifyfilter_domain_LlamaCppNativeBridge_inferNative(
        JNIEnv *env,
        jobject /* this */,
        jstring modelPath,
        jstring prompt,
        jint maxOutputTokens,
        jint threads,
        jfloat temperature
) {
    (void) temperature;

    std::lock_guard<std::mutex> lock(g_mutex);

    const std::string model_path = get_utf_chars(env, modelPath);
    const std::string prompt_text = get_utf_chars(env, prompt);
    if (model_path.empty() || prompt_text.empty()) {
        return env->NewStringUTF("");
    }

    if (!ensure_backend()) {
        return env->NewStringUTF("");
    }
    if (!ensure_model(model_path)) {
        return env->NewStringUTF("");
    }

    const std::string raw = run_inference(prompt_text, maxOutputTokens, threads);
    return env->NewStringUTF(raw.c_str());
}
