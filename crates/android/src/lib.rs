use jni::{
    objects::{JClass, JString},
    sys::jstring,
    JNIEnv,
};

#[no_mangle]
pub extern "system" fn Java_org_chessarrows_Scanner_rank(
    mut env: JNIEnv,
    _: JClass,
    fen: JString,
) -> jstring {
    let Ok(input) = env.get_string(&fen) else {
        return std::ptr::null_mut();
    };
    let response = panah_core::run(&String::from(input));
    env.new_string(response)
        .map(JString::into_raw)
        .unwrap_or(std::ptr::null_mut())
}
