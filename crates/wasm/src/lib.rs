use std::cell::RefCell;
thread_local! {
    static INPUT: RefCell<[u8;512]> = const { RefCell::new([0;512]) };
    static OUTPUT: RefCell<String> = const { RefCell::new(String::new()) };
}
#[no_mangle]
pub extern "C" fn input() -> *mut u8 {
    INPUT.with_borrow_mut(|v| v.as_mut_ptr())
}
#[no_mangle]
pub extern "C" fn analyse(n: usize) -> *const u8 {
    let response = INPUT
        .with_borrow(|v| panah_core::run(std::str::from_utf8(&v[..n.min(v.len())]).unwrap_or("")));
    OUTPUT.with_borrow_mut(|s| {
        *s = response;
        s.as_ptr()
    })
}
#[no_mangle]
pub extern "C" fn length() -> usize {
    OUTPUT.with_borrow(String::len)
}
